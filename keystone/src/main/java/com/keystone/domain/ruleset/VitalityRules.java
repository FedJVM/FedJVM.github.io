// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

public record VitalityRules(int maxHealthPoints, float hitboxHalfWidth, float hitboxHalfHeight) {
    public VitalityRules {
        RulesetBounds.requirePositiveWithin(maxHealthPoints, PlatformCeilings.MAX_HEALTH_POINTS, "maxHealthPoints");
        RulesetBounds.requirePositiveWithin(hitboxHalfWidth, PlatformCeilings.MAX_HITBOX_HALF_EXTENT_UNITS, "hitboxHalfWidth");
        RulesetBounds.requirePositiveWithin(hitboxHalfHeight, PlatformCeilings.MAX_HITBOX_HALF_EXTENT_UNITS, "hitboxHalfHeight");
    }
}
