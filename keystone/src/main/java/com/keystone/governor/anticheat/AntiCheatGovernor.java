// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.anticheat;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.anticheat.AnomalyScore;
import com.keystone.domain.anticheat.AntiCheatPolicy;
import com.keystone.domain.anticheat.CheatEvidence;
import com.keystone.domain.anticheat.Embedding;
import com.keystone.domain.anticheat.InputTelemetryResource;
import com.keystone.domain.anticheat.TrustScoreVector;
import com.keystone.domain.anticheat.VerdictCase;
import com.keystone.domain.anticheat.VerdictState;
import com.keystone.domain.anticheat.VerdictThresholds;
import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.capability.ActorKind;
import com.keystone.domain.capability.OperatorCapability;
import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.capability.SystemCapability;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.VerdictId;
import com.keystone.domain.mutation.ResourceKind;
import com.keystone.domain.mutation.ResourceNotFound;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.rules.ConstraintLevel;
import com.keystone.domain.rules.RejectionFact;
import com.keystone.governor.EventTopics;
import com.keystone.governor.MutationGateway;
import com.keystone.governor.ResourceAccess;
import com.keystone.governor.arena.AuthoritativeArenaGovernor;
import com.keystone.governor.arena.TelemetryBatch;
import com.keystone.governor.social.SocialGraphGovernor;
import com.keystone.storage.BehaviorVectorIndex;
import com.keystone.storage.EventBus;
import com.keystone.storage.ScoredSignatureMatch;
import com.keystone.storage.TelemetryStore;
import com.keystone.storage.VerdictStore;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AntiCheatGovernor {
    private static final SystemCapability ANTI_CHEAT = new SystemCapability("anti-cheat");
    private static final String POLICY_RESOURCE_ID = "current";
    private static final String BEHAVIOR_FALLBACK_CODE = "BEHAVIORAL_ANOMALY";
    private static final String REPEATED_VIOLATIONS_CODE = "REPEATED_CONSTRAINT_VIOLATIONS";
    private static final int CLOSEST_SIGNATURE_COUNT = 1;
    private static final int INITIAL_POLICY_VERSION = 1;
    private static final Set<ConstraintLevel> CHEAT_RELEVANT_LEVELS = Set.of(ConstraintLevel.FIELD, ConstraintLevel.AGGREGATE);

    private final TelemetryStore telemetryStore;
    private final BehaviorVectorIndex vectorIndex;
    private final VerdictStore verdictStore;
    private final MutationGateway gateway;
    private final EventBus eventBus;
    private final AuthoritativeArenaGovernor arenaGovernor;
    private final SocialGraphGovernor socialGovernor;
    private final KeystoneProperties.AntiCheat initialSettings;

    public AntiCheatGovernor(
        TelemetryStore telemetryStore,
        BehaviorVectorIndex vectorIndex,
        VerdictStore verdictStore,
        MutationGateway gateway,
        EventBus eventBus,
        AuthoritativeArenaGovernor arenaGovernor,
        SocialGraphGovernor socialGovernor,
        KeystoneProperties properties
    ) {
        this.telemetryStore = telemetryStore;
        this.vectorIndex = vectorIndex;
        this.verdictStore = verdictStore;
        this.gateway = gateway;
        this.eventBus = eventBus;
        this.arenaGovernor = arenaGovernor;
        this.socialGovernor = socialGovernor;
        this.initialSettings = properties.anticheat();
    }

    @PostConstruct
    void initialize() {
        if (verdictStore.findPolicy().isEmpty()) {
            gateway.create(policyAccess(), "initializePolicy", ANTI_CHEAT, () -> new AntiCheatPolicy(
                new VerdictThresholds(initialSettings.watchThreshold(), initialSettings.anomalyThreshold()),
                initialSettings.rejectionsBeforeQuarantine(),
                initialSettings.collusionWeightPerIncident(),
                INITIAL_POLICY_VERSION));
        }
        eventBus.subscribe(EventTopics.TELEMETRY, this::evaluateTelemetry);
        eventBus.subscribe(EventTopics.REJECTIONS, this::recordRejection);
    }

    public List<TrustScoreVector> evaluateTelemetry(TelemetryBatch batch) {
        telemetryStore.append(batch.samples());
        Map<PlayerId, List<InputTelemetryResource>> samplesByPlayer = batch.samples().stream()
            .collect(Collectors.groupingBy(InputTelemetryResource::playerId));
        List<TrustScoreVector> vectors = new ArrayList<>();
        samplesByPlayer.forEach((playerId, samples) -> vectors.add(scorePlayer(batch.matchId(), playerId, samples.getLast())));
        return vectors;
    }

    public void recordRejection(RejectionFact fact) {
        boolean isPlayerInMatch = fact.actor().kind() == ActorKind.PLAYER && fact.resource().kind() == ResourceKind.MATCH;
        if (!isPlayerInMatch || !CHEAT_RELEVANT_LEVELS.contains(fact.rejection().level())) {
            return;
        }
        MatchId matchId = MatchId.of(fact.resource().id());
        PlayerId playerId = PlayerId.of(fact.actor().id());
        int rejectionCount = telemetryStore.recordRejection(matchId, playerId, fact);
        AntiCheatPolicy policy = currentPolicy();
        float severity = Math.min(1.0f, (float) rejectionCount / policy.rejectionsBeforeQuarantine());
        boolean isRepeatOffender = rejectionCount >= policy.rejectionsBeforeQuarantine();
        CheatEvidence evidence = new CheatEvidence(
            playerId,
            isRepeatOffender ? REPEATED_VIOLATIONS_CODE : fact.rejection().rule().name(),
            new AnomalyScore(severity),
            arenaGovernor.currentTick(matchId),
            "rejection #%d: %s".formatted(rejectionCount, fact.rejection().detail()),
            fact.rejectedAt());
        VerdictCase verdictCase = recordEvidence(playerId, matchId, evidence);
        if (isRepeatOffender) {
            quarantine(verdictCase, evidence, policy);
        }
    }

    public List<VerdictCaseView> quarantinedCases(OperatorCapability operator) {
        return verdictStore.findQuarantined().stream().map(VerdictCaseView::of).toList();
    }

    public VerdictCaseView verdictCase(OperatorCapability operator, VerdictId verdictId) {
        return VerdictCaseView.of(requireCase(verdictId));
    }

    public VerdictCaseView upholdVerdict(OperatorCapability operator, VerdictId verdictId, String note) {
        VerdictCase upheld = gateway.mutate(caseAccess(verdictId), "upholdVerdict", note, operator,
            (current, reviewNote, reviewer) -> current.uphold(reviewer.operatorId(), reviewNote, gateway.now())).after();
        if (socialGovernor.isInGoodStanding(upheld.suspect())) {
            socialGovernor.restrict(upheld.suspect(), "verdict " + verdictId + " upheld: " + note, operator);
        }
        return VerdictCaseView.of(upheld);
    }

    public VerdictCaseView overturnVerdict(OperatorCapability operator, VerdictId verdictId, String note) {
        VerdictCase overturned = gateway.mutate(caseAccess(verdictId), "overturnVerdict", note, operator,
            (current, reviewNote, reviewer) -> current.overturn(reviewer.operatorId(), reviewNote, gateway.now())).after();
        if (socialGovernor.isRestricted(overturned.suspect())) {
            socialGovernor.reinstate(overturned.suspect(), operator);
        }
        return VerdictCaseView.of(overturned);
    }

    public List<PlayerVerdictView> verdictsOf(PlayerCapability player) {
        return verdictStore.findBySuspect(player.playerId()).stream().map(PlayerVerdictView::of).toList();
    }

    public PlayerVerdictView requestAppeal(PlayerCapability player, VerdictId verdictId) {
        player.requireActsAs(requireCase(verdictId).suspect());
        return PlayerVerdictView.of(gateway.mutate(caseAccess(verdictId), "requestAppeal", verdictId, player,
            (current, ignored, capability) -> current.requestAppeal()).after());
    }

    public AntiCheatPolicyView policy(OperatorCapability operator) {
        return AntiCheatPolicyView.of(currentPolicy());
    }

    public AntiCheatPolicyView revisePolicy(OperatorCapability operator, VerdictThresholds thresholds, int rejectionsBeforeQuarantine) {
        return AntiCheatPolicyView.of(gateway.mutate(policyAccess(), "revisePolicy", thresholds, operator,
            (current, newThresholds, capability) -> current.revise(newThresholds, rejectionsBeforeQuarantine)).after());
    }

    private TrustScoreVector scorePlayer(MatchId matchId, PlayerId playerId, InputTelemetryResource latestSample) {
        BehaviorFeatures features = BehaviorFeatures.extractFrom(telemetryStore.windowStats(matchId, playerId));
        Embedding embedding = features.toEmbedding();
        Optional<ScoredSignatureMatch> closestSignature = vectorIndex.searchClosestSignatures(embedding, CLOSEST_SIGNATURE_COUNT)
            .stream().findFirst();
        float similarity = closestSignature.map(ScoredSignatureMatch::cosineSimilarity).orElse(0f);
        AnomalyScore score = new AnomalyScore(Math.clamp(similarity * features.intensity(), 0f, 1f));
        AntiCheatPolicy policy = currentPolicy();
        TrustScoreVector vector = TrustScoreVector.evaluate(
            latestSample.sessionId(), playerId, matchId, embedding, score, policy.thresholds(), gateway.now());
        vectorIndex.storeSessionVector(vector);

        if (vector.verdictState() != VerdictState.CLEAN) {
            String violationCode = closestSignature.map(match -> match.signature().label()).orElse(BEHAVIOR_FALLBACK_CODE);
            CheatEvidence evidence = new CheatEvidence(playerId, violationCode, score, latestSample.serverTick(),
                "behavior embedding resembles " + violationCode + " (similarity %.2f)".formatted(similarity), gateway.now());
            VerdictCase verdictCase = recordEvidence(playerId, matchId, evidence);
            if (vector.verdictState() == VerdictState.QUARANTINE) {
                quarantine(verdictCase, evidence, policy);
            }
        }
        return vector;
    }

    private VerdictCase recordEvidence(PlayerId playerId, MatchId matchId, CheatEvidence evidence) {
        ResourceRef openCaseSlot = new ResourceRef(ResourceKind.VERDICT, "open:" + playerId + "@" + matchId);
        return gateway.withLock(openCaseSlot, () -> verdictStore.findOpenCase(playerId, matchId)
            .map(existing -> gateway.mutate(caseAccess(existing.verdictId()), "addEvidence", evidence, ANTI_CHEAT,
                (current, newEvidence, capability) -> current.addEvidence(newEvidence)).after())
            .orElseGet(() -> {
                VerdictCase opened = VerdictCase.open(playerId, matchId, evidence, gateway.now());
                return gateway.create(caseAccess(opened.verdictId()), "openVerdict", ANTI_CHEAT, () -> opened).after();
            }));
    }

    private void quarantine(VerdictCase verdictCase, CheatEvidence evidence, AntiCheatPolicy policy) {
        gateway.mutate(caseAccess(verdictCase.verdictId()), "escalateToQuarantine", evidence, ANTI_CHEAT,
            (current, ignored, capability) -> current.escalateToQuarantine(gateway.now()));
        arenaGovernor.quarantine(verdictCase.matchId(), evidence, ANTI_CHEAT)
            .ifPresent(voided -> recordCollusionWithRoster(verdictCase.suspect(), voided, policy));
    }

    private void recordCollusionWithRoster(PlayerId suspect, MatchSessionResource.QuarantinedVoid voided, AntiCheatPolicy policy) {
        voided.roster().keySet().stream()
            .filter(peer -> !peer.equals(suspect))
            .forEach(peer -> socialGovernor.recordCollusion(suspect, peer, policy.collusionWeightPerIncident(), ANTI_CHEAT));
    }

    private AntiCheatPolicy currentPolicy() {
        return verdictStore.findPolicy().orElseThrow(() -> new IllegalStateException("anti-cheat policy is not initialized"));
    }

    private VerdictCase requireCase(VerdictId verdictId) {
        return verdictStore.find(verdictId).orElseThrow(() -> new ResourceNotFound(ResourceRef.of(ResourceKind.VERDICT, verdictId)));
    }

    private ResourceAccess<VerdictCase> caseAccess(VerdictId verdictId) {
        return new ResourceAccess<>(ResourceRef.of(ResourceKind.VERDICT, verdictId), () -> verdictStore.find(verdictId), verdictStore::save);
    }

    private ResourceAccess<AntiCheatPolicy> policyAccess() {
        return new ResourceAccess<>(new ResourceRef(ResourceKind.ANTICHEAT_POLICY, POLICY_RESOURCE_ID),
            verdictStore::findPolicy, verdictStore::savePolicy);
    }
}
