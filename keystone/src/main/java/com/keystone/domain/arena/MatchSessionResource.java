// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.anticheat.CheatEvidence;
import com.keystone.domain.economy.LedgerUnits;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.mutation.DescribesState;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.ruleset.ArenaLayout;
import com.keystone.domain.ruleset.MatchRules;
import com.keystone.domain.ruleset.VitalityRules;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Collectors;

public sealed interface MatchSessionResource extends DescribesState
    permits MatchSessionResource.LobbyForming,
            MatchSessionResource.ActiveSimulation,
            MatchSessionResource.QuarantinedVoid,
            MatchSessionResource.Settled {

    MatchId matchId();

    GameId gameId();

    MatchRules rules();

    Map<PlayerId, PlayerOrigin> roster();

    default boolean isRostered(PlayerId playerId) {
        return roster().containsKey(playerId);
    }

    default void requireRostered(PlayerId playerId) {
        Constraints.require(isRostered(playerId), RuleId.ROSTER_MEMBERSHIP,
            () -> playerId + " is not on the roster of match " + matchId());
    }

    default ConstraintViolation illegalTransition(String transitionName) {
        return new ConstraintViolation(RuleId.MATCH_STATE,
            "cannot " + transitionName + " match " + matchId() + " in state " + getClass().getSimpleName());
    }

    default String stageName() {
        return getClass().getSimpleName();
    }

    @Override
    default String describeState() {
        return stageName();
    }

    record LobbyForming(
        MatchId matchId,
        GameId gameId,
        MatchRules rules,
        Map<PlayerId, PlayerOrigin> roster,
        Instant createdAt
    ) implements MatchSessionResource {
        public LobbyForming {
            Objects.requireNonNull(matchId, "matchId required");
            Objects.requireNonNull(gameId, "gameId required");
            Objects.requireNonNull(rules, "rules required");
            Objects.requireNonNull(createdAt, "createdAt required");
            roster = Map.copyOf(roster);
            int rosterSize = roster.size();
            int maxPlayers = rules.limits().format().maxPlayers();
            Constraints.require(rosterSize >= 1 && rosterSize <= maxPlayers, RuleId.ROSTER_SIZE,
                () -> "a lobby holds 1-%d players, got %d".formatted(maxPlayers, rosterSize));
        }

        public LobbyForming join(PlayerId playerId, PlayerOrigin origin) {
            if (isRostered(playerId)) {
                return this;
            }
            Map<PlayerId, PlayerOrigin> grownRoster = new HashMap<>(roster);
            grownRoster.put(playerId, origin);
            return new LobbyForming(matchId, gameId, rules, grownRoster, createdAt);
        }

        public ActiveSimulation lockRosterAndSeed(long physicsSeed, Instant at) {
            int minPlayers = rules.limits().format().minPlayers();
            Constraints.require(roster.size() >= minPlayers, RuleId.ROSTER_SIZE,
                () -> "match needs at least %d players, has %d".formatted(minPlayers, roster.size()));
            Map<PlayerId, EntityPhysicsState> entities = spawnInSeededOrder(physicsSeed);
            HitboxHistory history = HitboxHistory.empty(rules.limits().timing().maxRewindTicks())
                .record(ServerTick.ZERO, ActiveSimulation.hitboxesOf(entities, rules.limits().vitality()));
            return new ActiveSimulation(
                matchId, gameId, rules, roster, physicsSeed, ServerTick.ZERO, entities, history,
                TickReport.quiet(ServerTick.ZERO), at);
        }

        private Map<PlayerId, EntityPhysicsState> spawnInSeededOrder(long physicsSeed) {
            List<PlayerId> spawnOrder = new ArrayList<>(roster.keySet());
            spawnOrder.sort(Comparator.comparing(PlayerId::value));
            Collections.shuffle(spawnOrder, new Random(physicsSeed));
            ArenaLayout layout = rules.limits().layout();
            Map<PlayerId, EntityPhysicsState> entities = new HashMap<>();
            for (int spawnSlot = 0; spawnSlot < spawnOrder.size(); spawnSlot++) {
                PlayerId playerId = spawnOrder.get(spawnSlot);
                entities.put(playerId, EntityPhysicsState.spawn(playerId, layout.spawnPoint(spawnSlot), rules));
            }
            return entities;
        }
    }

    record ActiveSimulation(
        MatchId matchId,
        GameId gameId,
        MatchRules rules,
        Map<PlayerId, PlayerOrigin> roster,
        long physicsSeed,
        ServerTick serverTick,
        Map<PlayerId, EntityPhysicsState> entities,
        HitboxHistory history,
        TickReport lastTick,
        Instant startedAt
    ) implements MatchSessionResource {
        public ActiveSimulation {
            Objects.requireNonNull(matchId, "matchId required");
            Objects.requireNonNull(gameId, "gameId required");
            Objects.requireNonNull(rules, "rules required");
            Objects.requireNonNull(serverTick, "serverTick required");
            Objects.requireNonNull(history, "history required");
            Objects.requireNonNull(lastTick, "lastTick required");
            Objects.requireNonNull(startedAt, "startedAt required");
            roster = Map.copyOf(roster);
            entities = Map.copyOf(entities);
        }

        public ActiveSimulation advanceTick(List<ValidatedPlayerIntent> intents) {
            ServerTick nextTick = serverTick.next();
            Map<PlayerId, EntityPhysicsState> nextEntities = new HashMap<>();
            entities.forEach((playerId, entity) -> nextEntities.put(playerId, entity.applyGravity(rules)));

            List<IntentResolution> resolutions = new ArrayList<>();
            List<HitEvent> hits = new ArrayList<>();
            List<ValidatedPlayerIntent> orderedIntents = intents.stream()
                .sorted(Comparator.comparing(intent -> intent.playerId().value()))
                .toList();
            for (ValidatedPlayerIntent intent : orderedIntents) {
                try {
                    applyIntent(intent, nextTick, nextEntities).ifPresent(hit -> hits.add(applyHit(hit, nextEntities)));
                    resolutions.add(IntentResolution.accepted(intent.playerId()));
                } catch (ConstraintViolation violation) {
                    resolutions.add(IntentResolution.rejected(intent.playerId(), violation.toRejection()));
                }
            }

            HitboxHistory nextHistory = history.record(nextTick, hitboxesOf(nextEntities, rules.limits().vitality()));
            return new ActiveSimulation(
                matchId, gameId, rules, roster, physicsSeed, nextTick, nextEntities, nextHistory,
                new TickReport(nextTick, resolutions, hits), startedAt);
        }

        public boolean isOver() {
            long livingPlayers = entities.values().stream().filter(EntityPhysicsState::isAlive).count();
            return livingPlayers <= 1 || serverTick.tick() >= rules.durationTicks();
        }

        public QuarantinedVoid flagIntegrityBreach(CheatEvidence evidence, Instant at) {
            Objects.requireNonNull(evidence, "CheatEvidence required to quarantine a match");
            return new QuarantinedVoid(matchId, gameId, rules, roster, serverTick, evidence, at);
        }

        public Settled concludeMatch(Instant at) {
            MatchOutcome outcome = MatchOutcome.rank(entities.values());
            Map<PlayerId, LedgerUnits> rewards = rules.limits().rewards().rewardsFor(outcome);
            return new Settled(matchId, gameId, rules, roster, serverTick, outcome, rewards, at);
        }

        static Map<PlayerId, BoundingHitbox> hitboxesOf(Map<PlayerId, EntityPhysicsState> entities, VitalityRules vitality) {
            return entities.values().stream()
                .filter(EntityPhysicsState::isAlive)
                .collect(Collectors.toMap(EntityPhysicsState::playerId, entity -> entity.hitbox(vitality)));
        }

        @Override
        public String describeState() {
            return "ActiveSimulation@tick" + serverTick;
        }

        private Optional<HitRegistrationClaim> applyIntent(
            ValidatedPlayerIntent intent,
            ServerTick currentTick,
            Map<PlayerId, EntityPhysicsState> workingEntities
        ) {
            requireRostered(intent.playerId());
            EntityPhysicsState actor = workingEntities.get(intent.playerId());
            EntityPhysicsState moved = actor.applyIntent(intent, currentTick, rules);
            Optional<HitRegistrationClaim> hit = intent.shot()
                .flatMap(shot -> resolveShot(moved, intent.clientViewTick(), shot, currentTick, workingEntities));
            workingEntities.put(intent.playerId(), moved);
            return hit;
        }

        private Optional<HitRegistrationClaim> resolveShot(
            EntityPhysicsState shooter,
            ServerTick clientViewTick,
            ShotIntent shot,
            ServerTick currentTick,
            Map<PlayerId, EntityPhysicsState> workingEntities
        ) {
            int maxRewindTicks = rules.limits().timing().maxRewindTicks();
            HitRegistrationClaim.requireWithinRewindWindow(clientViewTick, currentTick, maxRewindTicks);
            Map<PlayerId, BoundingHitbox> historicalHitboxes = history.at(clientViewTick)
                .orElseThrow(() -> new ConstraintViolation(RuleId.REWIND_WINDOW, "no server snapshot for tick " + clientViewTick));

            List<PlayerId> candidates = historicalHitboxes.keySet().stream()
                .filter(playerId -> !playerId.equals(shooter.playerId()))
                .filter(playerId -> workingEntities.get(playerId).isAlive())
                .sorted(Comparator.comparing(PlayerId::value))
                .toList();
            List<BoundingHitbox> candidateBoxes = candidates.stream().map(historicalHitboxes::get).toList();
            RaycastVector shotRay = RaycastVector.from(
                shooter.position(), shot.direction(), rules.limits().weapon().shotRangeUnits());
            List<BoundingHitbox> walls = rules.limits().layout().walls();

            Optional<PlayerId> serverResolvedTarget = nearestUnoccludedTarget(shotRay, candidates, candidateBoxes, walls);
            Optional<PlayerId> aimedTarget = shot.claimedTarget().or(() -> serverResolvedTarget);
            if (aimedTarget.isEmpty()) {
                return Optional.empty();
            }
            PlayerId target = aimedTarget.get();
            BoundingHitbox targetBox = historicalHitboxes.get(target);
            Constraints.require(targetBox != null && candidates.contains(target), RuleId.SHOT_GEOMETRY,
                () -> "claimed target " + target + " was not a living opponent at tick " + clientViewTick);
            return Optional.of(new HitRegistrationClaim(
                shooter.playerId(), target, clientViewTick, currentTick, maxRewindTicks, targetBox, shotRay, walls));
        }

        private static Optional<PlayerId> nearestUnoccludedTarget(
            RaycastVector shotRay,
            List<PlayerId> candidates,
            List<BoundingHitbox> candidateBoxes,
            List<BoundingHitbox> walls
        ) {
            float[] distances = RayHitboxIntersection.entryDistancesSimd(shotRay, candidateBoxes);
            float nearestWall = HitRegistrationClaim.nearestObstacleDistance(shotRay, walls);
            int nearestIndex = -1;
            for (int index = 0; index < distances.length; index++) {
                boolean isCloser = nearestIndex < 0 || distances[index] < distances[nearestIndex];
                if (distances[index] < nearestWall && isCloser) {
                    nearestIndex = index;
                }
            }
            return nearestIndex < 0 ? Optional.empty() : Optional.of(candidates.get(nearestIndex));
        }

        private HitEvent applyHit(HitRegistrationClaim hit, Map<PlayerId, EntityPhysicsState> workingEntities) {
            int damage = rules.limits().weapon().damagePoints();
            EntityPhysicsState damagedTarget = workingEntities.get(hit.target()).withDamageTaken(damage);
            workingEntities.put(hit.target(), damagedTarget);
            boolean isElimination = !damagedTarget.isAlive();
            if (isElimination) {
                workingEntities.computeIfPresent(hit.attacker(), (attackerId, attacker) -> attacker.withElimination());
            }
            return new HitEvent(hit.attacker(), hit.target(), damage, isElimination);
        }
    }

    record QuarantinedVoid(
        MatchId matchId,
        GameId gameId,
        MatchRules rules,
        Map<PlayerId, PlayerOrigin> roster,
        ServerTick haltedAtTick,
        CheatEvidence evidence,
        Instant quarantinedAt
    ) implements MatchSessionResource {
        public QuarantinedVoid {
            Objects.requireNonNull(matchId, "matchId required");
            Objects.requireNonNull(haltedAtTick, "haltedAtTick required");
            Objects.requireNonNull(evidence, "evidence required");
            Objects.requireNonNull(quarantinedAt, "quarantinedAt required");
            roster = Map.copyOf(roster);
        }
    }

    record Settled(
        MatchId matchId,
        GameId gameId,
        MatchRules rules,
        Map<PlayerId, PlayerOrigin> roster,
        ServerTick finalTick,
        MatchOutcome outcome,
        Map<PlayerId, LedgerUnits> rewardsByPlayer,
        Instant settledAt
    ) implements MatchSessionResource {
        public Settled {
            Objects.requireNonNull(matchId, "matchId required");
            Objects.requireNonNull(finalTick, "finalTick required");
            Objects.requireNonNull(outcome, "outcome required");
            Objects.requireNonNull(settledAt, "settledAt required");
            roster = Map.copyOf(roster);
            rewardsByPlayer = Map.copyOf(rewardsByPlayer);
            Constraints.require(rewardsByPlayer.keySet().equals(roster.keySet()), RuleId.REWARD_CONSERVATION,
                () -> "rewards must be granted to exactly the rostered players");
            Constraints.require(rewardsByPlayer.equals(rules.limits().rewards().rewardsFor(outcome)), RuleId.REWARD_CONSERVATION,
                () -> "rewards do not match what the ruleset grants for the recorded outcome");
        }

        public PlayerOrigin originOf(PlayerId playerId) {
            return roster.getOrDefault(playerId, PlayerOrigin.DIRECT_PORTAL);
        }

        public LedgerUnits totalRewards() {
            return rewardsByPlayer.values().stream().reduce(LedgerUnits.ZERO, LedgerUnits::add);
        }
    }
}
