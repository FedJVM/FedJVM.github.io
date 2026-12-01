// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record RaycastVector(
    float originX, float originY, float originZ,
    float directionX, float directionY, float directionZ,
    float maxDistanceUnits
) {
    public static final float MIN_DIRECTION_LENGTH = 1e-5f;
    public static final float MAX_DISTANCE_UNITS = 5_000f;

    public RaycastVector {
        Constraints.requireFinite(originX, "originX");
        Constraints.requireFinite(originY, "originY");
        Constraints.requireFinite(originZ, "originZ");
        float directionLength = new Vector3(directionX, directionY, directionZ).length();
        Constraints.require(directionLength >= MIN_DIRECTION_LENGTH, RuleId.RAY_DIRECTION_NON_ZERO,
            () -> "shot direction cannot be the zero vector");
        directionX /= directionLength;
        directionY /= directionLength;
        directionZ /= directionLength;
        Constraints.require(maxDistanceUnits > 0f && maxDistanceUnits <= MAX_DISTANCE_UNITS, RuleId.RAY_DISTANCE_RANGE,
            () -> "shot range must be within (0, " + MAX_DISTANCE_UNITS + "]");
    }

    public static RaycastVector from(Vector3 origin, Vector3 direction, float maxDistanceUnits) {
        return new RaycastVector(
            origin.x(), origin.y(), origin.z(), direction.x(), direction.y(), direction.z(), maxDistanceUnits);
    }

    public static RaycastVector between(Vector3 from, Vector3 to) {
        Vector3 offset = to.minus(from);
        return from(from, offset, Math.max(offset.length(), MIN_DIRECTION_LENGTH));
    }
}
