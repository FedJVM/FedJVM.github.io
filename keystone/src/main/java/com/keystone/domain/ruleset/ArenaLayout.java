// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

import com.keystone.domain.arena.BoundingHitbox;
import com.keystone.domain.arena.Vector3;

import java.util.List;

public record ArenaLayout(float halfSizeUnits, float spawnSpacingUnits, List<BoundingHitbox> walls) {
    public ArenaLayout {
        RulesetBounds.requirePositiveWithin(halfSizeUnits, PlatformCeilings.MAX_ARENA_HALF_SIZE_UNITS, "halfSizeUnits");
        RulesetBounds.requirePositiveWithin(spawnSpacingUnits, PlatformCeilings.MAX_ARENA_HALF_SIZE_UNITS, "spawnSpacingUnits");
        walls = List.copyOf(walls);
        RulesetBounds.requireWithin(walls.size(), 0, PlatformCeilings.MAX_WALLS, "wall count");
    }

    public Vector3 spawnPoint(int spawnSlot) {
        float offset = spawnSlot * spawnSpacingUnits - halfSizeUnits / 2f;
        return new Vector3(Math.clamp(offset, -halfSizeUnits, halfSizeUnits), 0f, 0f);
    }

    public Vector3 confine(Vector3 position) {
        return new Vector3(
            Math.clamp(position.x(), -halfSizeUnits, halfSizeUnits),
            Math.clamp(position.y(), 0f, halfSizeUnits),
            Math.clamp(position.z(), -halfSizeUnits, halfSizeUnits));
    }
}
