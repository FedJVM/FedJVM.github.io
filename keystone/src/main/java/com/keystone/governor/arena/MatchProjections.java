// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.arena.EntityPhysicsState;
import com.keystone.domain.arena.HitRegistrationClaim;
import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.arena.RaycastVector;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.ruleset.MatchRules;
import com.keystone.governor.anticheat.EvidenceView;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

final class MatchProjections {
    private static final float SAME_POSITION_DISTANCE = 1e-3f;
    private static final String DIRECT_PORTAL_ORIGIN = "DIRECT_PORTAL";

    private MatchProjections() {}

    static PlayerMatchView forPlayer(MatchSessionResource session, PlayerId viewer) {
        session.requireRostered(viewer);
        return switch (session) {
            case MatchSessionResource.ActiveSimulation active -> activeViewFor(active, viewer);
            case MatchSessionResource.Settled settled -> new PlayerMatchView(
                settled.matchId().value(), settled.stageName(), settled.finalTick().tick(), settled.finalTick().tick(),
                null, List.of(), List.of(), placements(settled));
            case MatchSessionResource.QuarantinedVoid voided -> new PlayerMatchView(
                voided.matchId().value(), voided.stageName(), voided.haltedAtTick().tick(), voided.haltedAtTick().tick(),
                null, List.of(), List.of(), List.of());
            case MatchSessionResource.LobbyForming lobby -> new PlayerMatchView(
                lobby.matchId().value(), lobby.stageName(), 0L, lobby.rules().durationTicks(),
                null, List.of(), List.of(), List.of());
        };
    }

    static SpectatorMatchView forSpectator(MatchSessionResource session) {
        return switch (session) {
            case MatchSessionResource.ActiveSimulation active -> new SpectatorMatchView(
                active.matchId().value(), active.gameId().value(), active.stageName(), active.serverTick().tick(),
                sortedEntities(active).stream().map(OpponentView::of).toList(), List.of());
            case MatchSessionResource.Settled settled -> new SpectatorMatchView(
                settled.matchId().value(), settled.gameId().value(), settled.stageName(), settled.finalTick().tick(),
                List.of(), placements(settled));
            default -> new SpectatorMatchView(
                session.matchId().value(), session.gameId().value(), session.stageName(), 0L, List.of(), List.of());
        };
    }

    static OperatorMatchView forOperator(MatchSessionResource session) {
        MatchRules rules = session.rules();
        Map<String, String> rosterOrigins = new TreeMap<>();
        session.roster().forEach((playerId, origin) -> rosterOrigins.put(playerId.value(), describeOrigin(origin)));
        return switch (session) {
            case MatchSessionResource.ActiveSimulation active -> new OperatorMatchView(
                active.matchId().value(), active.gameId().value(), active.stageName(), rules.rulesetId().value(),
                rules.gravityMultiplier(), rules.matchDurationSeconds(), active.physicsSeed(), active.serverTick().tick(),
                rosterOrigins, sortedEntities(active).stream().map(SelfView::of).toList(), null, List.of());
            case MatchSessionResource.QuarantinedVoid voided -> new OperatorMatchView(
                voided.matchId().value(), voided.gameId().value(), voided.stageName(), rules.rulesetId().value(),
                rules.gravityMultiplier(), rules.matchDurationSeconds(), null, voided.haltedAtTick().tick(),
                rosterOrigins, List.of(), EvidenceView.of(voided.evidence()), List.of());
            case MatchSessionResource.Settled settled -> new OperatorMatchView(
                settled.matchId().value(), settled.gameId().value(), settled.stageName(), rules.rulesetId().value(),
                rules.gravityMultiplier(), rules.matchDurationSeconds(), null, settled.finalTick().tick(),
                rosterOrigins, List.of(), null, placements(settled));
            case MatchSessionResource.LobbyForming lobby -> new OperatorMatchView(
                lobby.matchId().value(), lobby.gameId().value(), lobby.stageName(), rules.rulesetId().value(),
                rules.gravityMultiplier(), rules.matchDurationSeconds(), null, null,
                rosterOrigins, List.of(), null, List.of());
        };
    }

    static MatchSummaryView summarize(MatchSessionResource session) {
        return new MatchSummaryView(
            session.matchId().value(), session.gameId().value(), session.stageName(), session.roster().size());
    }

    static boolean canPerceive(EntityPhysicsState viewer, EntityPhysicsState opponent, MatchRules rules) {
        if (!opponent.isAlive()) {
            return false;
        }
        float distance = viewer.position().distanceTo(opponent.position());
        if (distance > rules.limits().perception().perceptionRangeUnits()) {
            return false;
        }
        if (distance < SAME_POSITION_DISTANCE) {
            return true;
        }
        RaycastVector lineOfSight = RaycastVector.between(viewer.position(), opponent.position());
        return HitRegistrationClaim.nearestObstacleDistance(lineOfSight, rules.limits().layout().walls()) > distance;
    }

    private static PlayerMatchView activeViewFor(MatchSessionResource.ActiveSimulation active, PlayerId viewer) {
        EntityPhysicsState self = active.entities().get(viewer);
        List<OpponentView> visibleOpponents = sortedEntities(active).stream()
            .filter(entity -> !entity.playerId().equals(viewer))
            .filter(opponent -> canPerceive(self, opponent, active.rules()))
            .map(OpponentView::of)
            .toList();
        List<HitView> hitsInvolvingViewer = active.lastTick().hits().stream()
            .filter(hit -> hit.attacker().equals(viewer) || hit.target().equals(viewer))
            .map(HitView::of)
            .toList();
        return new PlayerMatchView(
            active.matchId().value(), active.stageName(), active.serverTick().tick(), active.rules().durationTicks(),
            SelfView.of(self), visibleOpponents, hitsInvolvingViewer, List.of());
    }

    private static List<EntityPhysicsState> sortedEntities(MatchSessionResource.ActiveSimulation active) {
        return active.entities().values().stream()
            .sorted(Comparator.comparing(entity -> entity.playerId().value()))
            .toList();
    }

    private static List<PlacementView> placements(MatchSessionResource.Settled settled) {
        return settled.outcome().placements().stream()
            .map(placement -> new PlacementView(
                placement.playerId().value(), placement.rank(), placement.eliminations(), placement.remainingHealth(),
                placement.survived(), settled.rewardsByPlayer().get(placement.playerId()).amount()))
            .toList();
    }

    private static String describeOrigin(PlayerOrigin origin) {
        return origin.tenantId().map(TenantId::value).orElse(DIRECT_PORTAL_ORIGIN);
    }
}
