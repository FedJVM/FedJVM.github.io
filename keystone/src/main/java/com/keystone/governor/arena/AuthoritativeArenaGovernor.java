// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.anticheat.CheatEvidence;
import com.keystone.domain.anticheat.InputTelemetryResource;
import com.keystone.domain.arena.EntityPhysicsState;
import com.keystone.domain.arena.IntentLifter;
import com.keystone.domain.arena.IntentResolution;
import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.arena.RawIntentFrame;
import com.keystone.domain.arena.ServerTick;
import com.keystone.domain.arena.ValidatedPlayerIntent;
import com.keystone.domain.capability.Actor;
import com.keystone.domain.capability.ActorKind;
import com.keystone.domain.capability.OperatorCapability;
import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.capability.SystemCapability;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.mutation.ResourceKind;
import com.keystone.domain.mutation.ResourceNotFound;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.mutation.Transition;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.IntentOutcome;
import com.keystone.domain.ruleset.MatchRules;
import com.keystone.governor.EventTopics;
import com.keystone.governor.MutationGateway;
import com.keystone.governor.RejectionView;
import com.keystone.governor.ResourceAccess;
import com.keystone.governor.asset.AssetBundleGovernor;
import com.keystone.governor.federation.FederationGovernor;
import com.keystone.storage.EventBus;
import com.keystone.storage.MatchStateStore;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class AuthoritativeArenaGovernor {
    public static final SystemCapability TICK_CLOCK = new SystemCapability("arena-tick-clock");

    private final MatchStateStore matchStore;
    private final MutationGateway gateway;
    private final EventBus eventBus;
    private final AssetBundleGovernor assetGovernor;
    private final FederationGovernor federationGovernor;
    private final MatchViewSink viewSink;
    private final KeystoneProperties.Simulation simulationSettings;
    private final Map<MatchId, MatchRuntime> runtimesByMatch = new ConcurrentHashMap<>();
    private final MatchClock matchClock = new MatchClock();

    public AuthoritativeArenaGovernor(
        MatchStateStore matchStore,
        MutationGateway gateway,
        EventBus eventBus,
        AssetBundleGovernor assetGovernor,
        FederationGovernor federationGovernor,
        MatchViewSink viewSink,
        KeystoneProperties properties
    ) {
        this.matchStore = matchStore;
        this.gateway = gateway;
        this.eventBus = eventBus;
        this.assetGovernor = assetGovernor;
        this.federationGovernor = federationGovernor;
        this.viewSink = viewSink;
        this.simulationSettings = properties.simulation();
    }

    public MatchId createMatch(GameId gameId, Map<PlayerId, PlayerOrigin> roster, SystemCapability capability) {
        MatchRules rules = assetGovernor.matchRulesFor(gameId, sharedPartnerTenant(roster).flatMap(federationGovernor::hostModifiers));
        MatchId matchId = MatchId.generate();
        List<Map.Entry<PlayerId, PlayerOrigin>> joinOrder = roster.entrySet().stream()
            .sorted(Comparator.comparing(entry -> entry.getKey().value()))
            .toList();
        Map.Entry<PlayerId, PlayerOrigin> creator = joinOrder.getFirst();
        gateway.create(matchAccess(matchId), "createLobby", capability, () -> new MatchSessionResource.LobbyForming(
            matchId, gameId, rules, Map.of(creator.getKey(), creator.getValue()), gateway.now()));
        for (Map.Entry<PlayerId, PlayerOrigin> joiner : joinOrder.subList(1, joinOrder.size())) {
            gateway.mutate(matchAccess(matchId), "joinLobby", joiner, capability,
                (session, entry, system) -> requireLobby(session).join(entry.getKey(), entry.getValue()));
        }
        startMatch(matchId, capability);
        return matchId;
    }

    public IntentOutcome<Integer> submitIntent(MatchId matchId, PlayerCapability player, RawIntentFrame frame) {
        try {
            MatchSessionResource session = requireMatch(matchId);
            if (!(session instanceof MatchSessionResource.ActiveSimulation simulation)) {
                throw session.illegalTransition("accept intents for");
            }
            simulation.requireRostered(player.playerId());
            ValidatedPlayerIntent intent = IntentLifter.lift(frame, player, simulation.rules(), gateway.now());
            MatchRuntime runtime = runtimesByMatch.get(matchId);
            if (runtime == null) {
                throw session.illegalTransition("accept intents for");
            }
            return IntentOutcome.accepted(runtime.enqueue(intent));
        } catch (ConstraintViolation violation) {
            gateway.reportRejection(player.actor(), matchRef(matchId), violation.toRejection());
            return IntentOutcome.rejected(violation.toRejection());
        }
    }

    public boolean advanceTick(MatchId matchId, SystemCapability clockCapability) {
        MatchRuntime runtime = runtimesByMatch.get(matchId);
        if (runtime == null || !(matchStore.find(matchId).orElse(null) instanceof MatchSessionResource.ActiveSimulation)) {
            stopRuntime(matchId);
            return false;
        }
        List<QueuedIntent> drained = runtime.drainOnePerPlayer();
        List<ValidatedPlayerIntent> intents = drained.stream().map(QueuedIntent::intent).toList();
        Transition<MatchSessionResource> tick;
        try {
            tick = gateway.mutate(matchAccess(matchId), "advanceTick", intents, clockCapability,
                (session, tickIntents, system) -> requireActive(session).advanceTick(tickIntents));
        } catch (ConstraintViolation matchNoLongerActive) {
            stopRuntime(matchId);
            return false;
        }
        var before = (MatchSessionResource.ActiveSimulation) tick.before().orElseThrow();
        var after = (MatchSessionResource.ActiveSimulation) tick.after();

        Optional<MatchSessionResource.Settled> settled = after.isOver() ? Optional.of(conclude(matchId, clockCapability)) : Optional.empty();
        reportTickRejections(matchId, after.lastTick().resolutions());
        publishTelemetry(matchId, runtime, telemetryFor(before, after, drained), settled.isPresent());
        settled.ifPresent(settledMatch -> eventBus.publish(EventTopics.MATCH_SETTLED, new MatchSettledEvent(settledMatch)));

        MatchSessionResource latest = matchStore.find(matchId).orElse(after);
        pushViews(latest);
        boolean isStillActive = latest instanceof MatchSessionResource.ActiveSimulation;
        if (!isStillActive) {
            stopRuntime(matchId);
        }
        return isStillActive;
    }

    public Optional<MatchSessionResource.QuarantinedVoid> quarantine(MatchId matchId, CheatEvidence evidence, SystemCapability capability) {
        if (!(matchStore.find(matchId).orElse(null) instanceof MatchSessionResource.ActiveSimulation)) {
            return Optional.empty();
        }
        try {
            MatchSessionResource voided = gateway.mutate(matchAccess(matchId), "flagIntegrityBreach", evidence, capability,
                (session, breachEvidence, system) -> requireActive(session).flagIntegrityBreach(breachEvidence, gateway.now())).after();
            stopRuntime(matchId);
            pushViews(voided);
            return Optional.of((MatchSessionResource.QuarantinedVoid) voided);
        } catch (ConstraintViolation alreadyConcluded) {
            return Optional.empty();
        }
    }

    public PlayerMatchView playerView(MatchId matchId, PlayerCapability player) {
        return MatchProjections.forPlayer(requireMatch(matchId), player.playerId());
    }

    public SpectatorMatchView spectatorView(MatchId matchId) {
        return MatchProjections.forSpectator(requireMatch(matchId));
    }

    public OperatorMatchView operatorView(MatchId matchId, OperatorCapability operator) {
        return MatchProjections.forOperator(requireMatch(matchId));
    }

    public List<MatchSummaryView> listMatches(OperatorCapability operator) {
        return matchStore.findAll().stream()
            .map(MatchProjections::summarize)
            .sorted(Comparator.comparing(MatchSummaryView::matchId))
            .toList();
    }

    public void requireRostered(MatchId matchId, PlayerId playerId) {
        requireMatch(matchId).requireRostered(playerId);
    }

    public ServerTick currentTick(MatchId matchId) {
        return switch (requireMatch(matchId)) {
            case MatchSessionResource.ActiveSimulation active -> active.serverTick();
            case MatchSessionResource.QuarantinedVoid voided -> voided.haltedAtTick();
            case MatchSessionResource.Settled settled -> settled.finalTick();
            case MatchSessionResource.LobbyForming lobby -> ServerTick.ZERO;
        };
    }

    public Set<PlayerId> rosterOf(MatchId matchId) {
        return requireMatch(matchId).roster().keySet();
    }

    @PreDestroy
    void stopAllClocks() {
        matchClock.stopAll();
    }

    private void startMatch(MatchId matchId, SystemCapability capability) {
        long physicsSeed = ThreadLocalRandom.current().nextLong();
        var simulation = (MatchSessionResource.ActiveSimulation) gateway.mutate(matchAccess(matchId), "lockRosterAndSeed",
            physicsSeed, capability, (session, seed, system) -> requireLobby(session).lockRosterAndSeed(seed, gateway.now())).after();
        runtimesByMatch.put(matchId, new MatchRuntime(simulationSettings.inputBufferCapacity(), simulationSettings.telemetryFlushTicks()));
        if (simulationSettings.clockAutostart()) {
            matchClock.start(matchId, simulation.rules().limits().timing().tickInterval(), () -> advanceTick(matchId, TICK_CLOCK));
        }
    }

    private MatchSessionResource.Settled conclude(MatchId matchId, SystemCapability capability) {
        return (MatchSessionResource.Settled) gateway.mutate(matchAccess(matchId), "concludeMatch", matchId, capability,
            (session, ignored, system) -> requireActive(session).concludeMatch(gateway.now())).after();
    }

    private void reportTickRejections(MatchId matchId, List<IntentResolution> resolutions) {
        for (IntentResolution resolution : resolutions) {
            resolution.rejection().ifPresent(rejection -> {
                gateway.reportRejection(new Actor(ActorKind.PLAYER, resolution.playerId().value()), matchRef(matchId), rejection);
                viewSink.deliverRejection(matchId, resolution.playerId(), RejectionView.of(rejection));
            });
        }
    }

    private List<InputTelemetryResource> telemetryFor(
        MatchSessionResource.ActiveSimulation before,
        MatchSessionResource.ActiveSimulation after,
        List<QueuedIntent> drained
    ) {
        Set<PlayerId> acceptedPlayers = after.lastTick().resolutions().stream()
            .filter(resolution -> resolution.rejection().isEmpty())
            .map(IntentResolution::playerId)
            .collect(Collectors.toSet());
        List<InputTelemetryResource> samples = new ArrayList<>();
        for (QueuedIntent queued : drained) {
            ValidatedPlayerIntent intent = queued.intent();
            if (!acceptedPlayers.contains(intent.playerId())) {
                continue;
            }
            EntityPhysicsState previous = before.entities().get(intent.playerId());
            samples.add(new InputTelemetryResource(
                intent.sessionId(), after.matchId(), intent.playerId(), after.serverTick(),
                queued.inputIntervalMs(), previous.aim().angularDistanceTo(intent.aim()),
                intent.movement().speedRatio(), intent.receivedAt()));
        }
        return samples;
    }

    private void publishTelemetry(MatchId matchId, MatchRuntime runtime, List<InputTelemetryResource> samples, boolean isFinalTick) {
        List<InputTelemetryResource> batch = runtime.collectTelemetry(samples)
            .orElseGet(() -> isFinalTick ? runtime.drainTelemetry() : List.of());
        if (!batch.isEmpty()) {
            eventBus.publish(EventTopics.TELEMETRY, new TelemetryBatch(matchId, batch));
        }
    }

    private void pushViews(MatchSessionResource session) {
        if (!viewSink.hasViewers(session.matchId())) {
            return;
        }
        for (PlayerId playerId : session.roster().keySet()) {
            viewSink.deliverView(session.matchId(), playerId, MatchProjections.forPlayer(session, playerId));
        }
    }

    private void stopRuntime(MatchId matchId) {
        runtimesByMatch.remove(matchId);
        matchClock.stop(matchId);
    }

    private static Optional<TenantId> sharedPartnerTenant(Map<PlayerId, PlayerOrigin> roster) {
        Set<Optional<TenantId>> origins = roster.values().stream().map(PlayerOrigin::tenantId).collect(Collectors.toSet());
        return origins.size() == 1 ? origins.iterator().next() : Optional.empty();
    }

    private static MatchSessionResource.LobbyForming requireLobby(MatchSessionResource session) {
        if (session instanceof MatchSessionResource.LobbyForming lobby) {
            return lobby;
        }
        throw session.illegalTransition("change the roster of");
    }

    private static MatchSessionResource.ActiveSimulation requireActive(MatchSessionResource session) {
        if (session instanceof MatchSessionResource.ActiveSimulation active) {
            return active;
        }
        throw session.illegalTransition("advance");
    }

    private MatchSessionResource requireMatch(MatchId matchId) {
        return matchStore.find(matchId).orElseThrow(() -> new ResourceNotFound(matchRef(matchId)));
    }

    private static ResourceRef matchRef(MatchId matchId) {
        return ResourceRef.of(ResourceKind.MATCH, matchId);
    }

    private ResourceAccess<MatchSessionResource> matchAccess(MatchId matchId) {
        return new ResourceAccess<>(matchRef(matchId), () -> matchStore.find(matchId), matchStore::save);
    }
}
