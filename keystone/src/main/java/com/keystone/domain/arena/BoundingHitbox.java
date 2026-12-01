// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record BoundingHitbox(
    float centerX, float centerY, float centerZ,
    float halfExtentX, float halfExtentY, float halfExtentZ
) {
    public static final float MAX_HALF_EXTENT_UNITS = 500f;

    public BoundingHitbox {
        Constraints.requireFinite(centerX, "centerX");
        Constraints.requireFinite(centerY, "centerY");
        Constraints.requireFinite(centerZ, "centerZ");
        requireValidHalfExtent(halfExtentX);
        requireValidHalfExtent(halfExtentY);
        requireValidHalfExtent(halfExtentZ);
    }

    public static BoundingHitbox around(Vector3 center, float halfWidth, float halfHeight) {
        return new BoundingHitbox(center.x(), center.y(), center.z(), halfWidth, halfHeight, halfWidth);
    }

    public Vector3 center() {
        return new Vector3(centerX, centerY, centerZ);
    }

    public float minX() { return centerX - halfExtentX; }
    public float maxX() { return centerX + halfExtentX; }
    public float minY() { return centerY - halfExtentY; }
    public float maxY() { return centerY + halfExtentY; }
    public float minZ() { return centerZ - halfExtentZ; }
    public float maxZ() { return centerZ + halfExtentZ; }

    private static void requireValidHalfExtent(float halfExtent) {
        Constraints.require(halfExtent > 0f && halfExtent <= MAX_HALF_EXTENT_UNITS, RuleId.HITBOX_EXTENT_RANGE,
            () -> "hitbox half-extents must be within (0, " + MAX_HALF_EXTENT_UNITS + "]");
    }
}
