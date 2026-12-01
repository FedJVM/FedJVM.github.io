// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.domain.arena.BoundingHitbox;

public record WallDocument(
    float centerX, float centerY, float centerZ,
    float halfExtentX, float halfExtentY, float halfExtentZ
) {
    public static WallDocument from(BoundingHitbox wall) {
        return new WallDocument(wall.centerX(), wall.centerY(), wall.centerZ(),
            wall.halfExtentX(), wall.halfExtentY(), wall.halfExtentZ());
    }

    public BoundingHitbox toHitbox() {
        return new BoundingHitbox(centerX, centerY, centerZ, halfExtentX, halfExtentY, halfExtentZ);
    }
}
