// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.social;

import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.mutation.DescribesState;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public record PlayerGraphResource(
    PlayerId playerId,
    SkillRating skillRating,
    Region preferredRegion,
    PlayerStanding standing,
    Map<PlayerId, TrustEdge> trustEdges
) implements DescribesState {
    public PlayerGraphResource {
        Objects.requireNonNull(playerId, "playerId required");
        Objects.requireNonNull(skillRating, "skillRating required");
        Objects.requireNonNull(preferredRegion, "preferredRegion required");
        Objects.requireNonNull(standing, "standing required");
        trustEdges = Map.copyOf(trustEdges);
    }

    public static PlayerGraphResource newcomer(PlayerId playerId, SkillRating skillRating, Region preferredRegion) {
        return new PlayerGraphResource(playerId, skillRating, preferredRegion, PlayerStanding.ACTIVE, Map.of());
    }

    public boolean isActive() {
        return standing instanceof PlayerStanding.Active;
    }

    public void requireActive() {
        if (!isActive()) {
            throw new ConstraintViolation(RuleId.PLAYER_STANDING, playerId + " is " + describeState());
        }
    }

    public float collusionWeightWith(PlayerId peer) {
        TrustEdge edge = trustEdges.get(peer);
        return edge == null ? TrustEdge.MIN_COLLUSION_WEIGHT : edge.collusionWeight();
    }

    public PlayerGraphResource recordCollusion(PlayerId peer, float weightDelta, Instant at) {
        Map<PlayerId, TrustEdge> updatedEdges = new HashMap<>(trustEdges);
        TrustEdge current = updatedEdges.getOrDefault(peer, TrustEdge.firstContact(peer, at));
        updatedEdges.put(peer, current.withAddedCollusionWeight(weightDelta, at));
        return new PlayerGraphResource(playerId, skillRating, preferredRegion, standing, updatedEdges);
    }

    public PlayerGraphResource restrict(String reason, Instant at) {
        if (standing instanceof PlayerStanding.Active) {
            return withStanding(new PlayerStanding.Restricted(reason, at));
        }
        throw illegalTransition("restrict");
    }

    public PlayerGraphResource ban(String reason, Instant at) {
        if (standing instanceof PlayerStanding.Banned) {
            throw illegalTransition("ban");
        }
        return withStanding(new PlayerStanding.Banned(reason, at));
    }

    public PlayerGraphResource reinstate() {
        if (standing instanceof PlayerStanding.Restricted) {
            return withStanding(PlayerStanding.ACTIVE);
        }
        throw illegalTransition("reinstate");
    }

    @Override
    public String describeState() {
        return standing.getClass().getSimpleName();
    }

    private PlayerGraphResource withStanding(PlayerStanding nextStanding) {
        return new PlayerGraphResource(playerId, skillRating, preferredRegion, nextStanding, trustEdges);
    }

    private ConstraintViolation illegalTransition(String transitionName) {
        return new ConstraintViolation(RuleId.PLAYER_STANDING,
            "cannot " + transitionName + " " + playerId + " while " + describeState());
    }
}
