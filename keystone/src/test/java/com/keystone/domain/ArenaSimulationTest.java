// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain;

import com.keystone.domain.arena.Aim;
import com.keystone.domain.arena.BoundingHitbox;
import com.keystone.domain.arena.EntityPhysicsState;
import com.keystone.domain.arena.IntentResolution;
import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.arena.MovementDelta;
import com.keystone.domain.arena.ServerTick;
import com.keystone.domain.arena.ShotIntent;
import com.keystone.domain.arena.ValidatedPlayerIntent;
import com.keystone.domain.arena.Vector3;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.SessionId;
import com.keystone.domain.rules.Rejection;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.ruleset.MatchRules;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArenaSimulationTest {
    private static final PlayerId SHOOTER = PlayerId.of("shooter");
    private static final PlayerId TARGET = PlayerId.of("target");

    @Test
    void cooldownAndAmmoAreMeasuredInServerTicks() {
        var simulation = startMatch(TestRulesets.standard());
        List<Optional<RuleId>> outcomes = new ArrayList<>();
        for (int tick = 0; tick < 24; tick++) {
            simulation = simulation.advanceTick(List.of(fire(simulation, Optional.empty())));
            outcomes.add(rejectionOf(simulation, SHOOTER));
        }
        long acceptedShots = outcomes.stream().filter(Optional::isEmpty).count();
        assertEquals(Optional.empty(), outcomes.get(0));
        assertEquals(Optional.of(RuleId.WEAPON_COOLDOWN), outcomes.get(1));
        assertTrue(outcomes.contains(Optional.of(RuleId.AMMO_AVAILABLE)), "magazine empties after three shots and must reload");
        assertTrue(acceptedShots <= 24 / TestRulesets.COOLDOWN_TICKS);
    }

    @Test
    void serverResolvesUnclaimedShotsAndRejectsFalseClaims() {
        var simulation = startMatch(TestRulesets.standard());
        var afterHit = simulation.advanceTick(List.of(fire(simulation, Optional.empty())));
        assertEquals(TestRulesets.MAX_HEALTH - TestRulesets.DAMAGE, afterHit.entities().get(TARGET).healthPoints());

        var fresh = startMatch(TestRulesets.standard());
        ValidatedPlayerIntent wrongDirection = intent(fresh, new Vector3(0f, 0f, 1f), Optional.of(TARGET), fresh.serverTick());
        var afterFalseClaim = fresh.advanceTick(List.of(wrongDirection));
        assertEquals(Optional.of(RuleId.SHOT_GEOMETRY), rejectionOf(afterFalseClaim, SHOOTER));
        assertEquals(TestRulesets.MAX_HEALTH, afterFalseClaim.entities().get(TARGET).healthPoints());
    }

    @Test
    void wallsBlockShotsAndStaleViewTicksAreRejected() {
        var probe = startMatch(TestRulesets.standard());
        Vector3 midpoint = probe.entities().get(SHOOTER).position().plus(probe.entities().get(TARGET).position()).scaledBy(0.5f);
        var walled = startMatch(TestRulesets.withWalls(List.of(BoundingHitbox.around(midpoint, 0.5f, 5f))));
        var blocked = walled.advanceTick(List.of(fire(walled, Optional.of(TARGET))));
        assertEquals(Optional.of(RuleId.SHOT_OCCLUDED), rejectionOf(blocked, SHOOTER));

        var simulation = startMatch(TestRulesets.standard());
        for (int tick = 0; tick < TestRulesets.MAX_REWIND_TICKS + 2; tick++) {
            simulation = simulation.advanceTick(List.of());
        }
        var stale = simulation.advanceTick(List.of(intent(simulation, directionToTarget(simulation), Optional.empty(), ServerTick.ZERO)));
        assertEquals(Optional.of(RuleId.REWIND_WINDOW), rejectionOf(stale, SHOOTER));
    }

    @Test
    void eliminationEndsTheMatchAndOutcomeDrivesRewards() {
        var simulation = startMatch(TestRulesets.standard());
        int shots = 0;
        while (!simulation.isOver()) {
            simulation = simulation.advanceTick(List.of(fire(simulation, Optional.empty())));
            if (rejectionOf(simulation, SHOOTER).isEmpty()) {
                shots++;
            }
        }
        assertEquals(TestRulesets.MAX_HEALTH / TestRulesets.DAMAGE, shots);
        var settled = simulation.concludeMatch(Instant.now());
        assertEquals(SHOOTER, settled.outcome().placements().getFirst().playerId());
        assertEquals(50 + 100 + 150, settled.rewardsByPlayer().get(SHOOTER).amount());
        assertEquals(50, settled.rewardsByPlayer().get(TARGET).amount());
    }

    @Test
    void gravityPullsAirborneEntitiesDownByTheMatchMultiplier() {
        MatchRules rules = TestRulesets.standard();
        EntityPhysicsState airborne = EntityPhysicsState.spawn(SHOOTER, new Vector3(0f, 10f, 0f), rules);
        assertEquals(10f - rules.fallUnitsPerTick(), airborne.applyGravity(rules).position().y(), 1e-5f);
        assertEquals(0f, EntityPhysicsState.spawn(SHOOTER, Vector3.ZERO, rules).applyGravity(rules).position().y());
    }

    static MatchSessionResource.ActiveSimulation startMatch(MatchRules rules) {
        return new MatchSessionResource.LobbyForming(MatchId.of("m1"), GameId.of("g1"), rules,
            Map.of(SHOOTER, PlayerOrigin.DIRECT_PORTAL, TARGET, PlayerOrigin.DIRECT_PORTAL), Instant.now())
            .lockRosterAndSeed(42L, Instant.now());
    }

    private static ValidatedPlayerIntent fire(MatchSessionResource.ActiveSimulation simulation, Optional<PlayerId> claimedTarget) {
        return intent(simulation, directionToTarget(simulation), claimedTarget, simulation.serverTick());
    }

    private static Vector3 directionToTarget(MatchSessionResource.ActiveSimulation simulation) {
        return simulation.entities().get(TARGET).position().minus(simulation.entities().get(SHOOTER).position());
    }

    private static ValidatedPlayerIntent intent(
        MatchSessionResource.ActiveSimulation simulation,
        Vector3 direction,
        Optional<PlayerId> claimedTarget,
        ServerTick viewTick
    ) {
        return new ValidatedPlayerIntent(SHOOTER, SessionId.of("s1"), viewTick,
            MovementDelta.stationary(simulation.rules().movementBudget()), Aim.FORWARD,
            Optional.of(new ShotIntent(direction, claimedTarget)), Instant.now());
    }

    private static Optional<RuleId> rejectionOf(MatchSessionResource.ActiveSimulation simulation, PlayerId playerId) {
        return simulation.lastTick().resolutions().stream()
            .filter(resolution -> resolution.playerId().equals(playerId))
            .findFirst()
            .flatMap(IntentResolution::rejection)
            .map(Rejection::rule);
    }
}
