// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

public record MovementRules(float maxUnitsPerMs, float fallUnitsPerTick) {
    public MovementRules {
        RulesetBounds.requirePositiveWithin(maxUnitsPerMs, PlatformCeilings.MAX_UNITS_PER_MS, "maxUnitsPerMs");
        RulesetBounds.requireWithin(fallUnitsPerTick, 0, PlatformCeilings.MAX_FALL_UNITS_PER_TICK, "fallUnitsPerTick");
    }
}
