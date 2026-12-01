// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.List;
import java.util.Objects;

public record HitRegistrationClaim(
    PlayerId attacker,
    PlayerId target,
    ServerTick clientViewTick,
    ServerTick currentServerTick,
    int maxRewindTicks,
    BoundingHitbox targetBox,
    RaycastVector shotRay,
    List<BoundingHitbox> obstacles
) {
    public HitRegistrationClaim {
        Objects.requireNonNull(attacker, "attacker required");
        Objects.requireNonNull(target, "target required");
        Objects.requireNonNull(clientViewTick, "clientViewTick required");
        Objects.requireNonNull(currentServerTick, "currentServerTick required");
        Objects.requireNonNull(targetBox, "targetBox required");
        Objects.requireNonNull(shotRay, "shotRay required");
        obstacles = List.copyOf(obstacles);
        requireWithinRewindWindow(clientViewTick, currentServerTick, maxRewindTicks);
        float targetDistance = RayHitboxIntersection.entryDistance(shotRay, targetBox);
        Constraints.require(targetDistance != RayHitboxIntersection.MISS, RuleId.SHOT_GEOMETRY,
            () -> "shot ray does not intersect " + target + "'s hitbox at tick " + clientViewTick);
        Constraints.require(nearestObstacleDistance(shotRay, obstacles) > targetDistance, RuleId.SHOT_OCCLUDED,
            () -> "shot at " + target + " passes through level geometry");
    }

    public static void requireWithinRewindWindow(ServerTick clientViewTick, ServerTick currentServerTick, int maxRewindTicks) {
        long rewindTicks = currentServerTick.ticksSince(clientViewTick);
        Constraints.require(rewindTicks >= 0L, RuleId.REWIND_WINDOW,
            () -> "client view tick %s is ahead of server tick %s".formatted(clientViewTick, currentServerTick));
        Constraints.require(rewindTicks <= maxRewindTicks, RuleId.REWIND_WINDOW,
            () -> "rewind of %d ticks exceeds the %d-tick window".formatted(rewindTicks, maxRewindTicks));
    }

    public static float nearestObstacleDistance(RaycastVector ray, List<BoundingHitbox> obstacles) {
        float nearest = RayHitboxIntersection.MISS;
        for (float distance : RayHitboxIntersection.entryDistancesSimd(ray, obstacles)) {
            nearest = Math.min(nearest, distance);
        }
        return nearest;
    }
}
