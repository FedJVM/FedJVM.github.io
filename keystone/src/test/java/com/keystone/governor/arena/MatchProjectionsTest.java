// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.TestRulesets;
import com.keystone.domain.arena.BoundingHitbox;
import com.keystone.domain.arena.EntityPhysicsState;
import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.arena.Vector3;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.ruleset.MatchRules;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchProjectionsTest {
    private static final PlayerId VIEWER = PlayerId.of("viewer");
    private static final PlayerId OPPONENT = PlayerId.of("opponent");

    @Test
    void opponentsBeyondPerceptionRangeOrBehindWallsAreNotProjected() {
        MatchRules open = TestRulesets.standard();
        EntityPhysicsState viewer = EntityPhysicsState.spawn(VIEWER, Vector3.ZERO, open);
        assertTrue(MatchProjections.canPerceive(viewer, EntityPhysicsState.spawn(OPPONENT, new Vector3(30f, 0f, 0f), open), open));
        assertFalse(MatchProjections.canPerceive(viewer,
            EntityPhysicsState.spawn(OPPONENT, new Vector3(TestRulesets.PERCEPTION_RANGE + 1f, 0f, 0f), open), open));

        MatchRules walled = TestRulesets.withWalls(List.of(new BoundingHitbox(15f, 0f, 0f, 1f, 5f, 5f)));
        assertFalse(MatchProjections.canPerceive(viewer, EntityPhysicsState.spawn(OPPONENT, new Vector3(30f, 0f, 0f), walled), walled));
        assertTrue(MatchProjections.canPerceive(viewer, EntityPhysicsState.spawn(OPPONENT, new Vector3(0f, 0f, 30f), walled), walled));
        assertFalse(MatchProjections.canPerceive(viewer, EntityPhysicsState.spawn(OPPONENT, new Vector3(5f, 0f, 0f), open).withDamageTaken(1_000), open));
    }

    @Test
    void playerViewsNeverExposeOpponentAmmoOrCooldownsAndSettledViewsHideEntities() {
        var active = new MatchSessionResource.LobbyForming(MatchId.of("m1"), GameId.of("g1"), TestRulesets.standard(),
            Map.of(VIEWER, PlayerOrigin.DIRECT_PORTAL, OPPONENT, PlayerOrigin.DIRECT_PORTAL), Instant.now())
            .lockRosterAndSeed(3L, Instant.now());
        PlayerMatchView view = MatchProjections.forPlayer(active, VIEWER);
        assertEquals(VIEWER.value(), view.self().playerId());
        assertEquals(1, view.visibleOpponents().size());
        assertEquals(List.of("playerId", "x", "y", "z", "aimYawDegrees", "aimPitchDegrees", "healthPoints"),
            Arrays.stream(OpponentView.class.getRecordComponents()).map(RecordComponent::getName).toList());

        PlayerMatchView settledView = MatchProjections.forPlayer(active.concludeMatch(Instant.now()), VIEWER);
        assertNull(settledView.self());
        assertEquals(2, settledView.outcome().size());
    }
}
