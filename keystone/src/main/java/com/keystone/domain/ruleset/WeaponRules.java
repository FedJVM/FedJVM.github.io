// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

public record WeaponRules(int cooldownTicks, int damagePoints, int ammoCapacity, int reloadTicks, float shotRangeUnits) {
    public WeaponRules {
        RulesetBounds.requirePositiveWithin(cooldownTicks, PlatformCeilings.MAX_COOLDOWN_TICKS, "cooldownTicks");
        RulesetBounds.requirePositiveWithin(damagePoints, PlatformCeilings.MAX_HEALTH_POINTS, "damagePoints");
        RulesetBounds.requirePositiveWithin(ammoCapacity, PlatformCeilings.MAX_AMMO_CAPACITY, "ammoCapacity");
        RulesetBounds.requirePositiveWithin(reloadTicks, PlatformCeilings.MAX_RELOAD_TICKS, "reloadTicks");
        RulesetBounds.requirePositiveWithin(shotRangeUnits, PlatformCeilings.MAX_SHOT_RANGE_UNITS, "shotRangeUnits");
    }
}
