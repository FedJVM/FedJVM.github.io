// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.domain.ruleset.RulesetLimits;

public record ClientRulesView(
    int tickRateHz,
    float maxUnitsPerMs,
    float maxUnitsPerTick,
    float fallUnitsPerTick,
    int weaponCooldownTicks,
    int ammoCapacity,
    int reloadTicks,
    int maxRewindTicks,
    float hitboxHalfWidth,
    float hitboxHalfHeight
) {
    public static ClientRulesView of(RulesetLimits limits) {
        return new ClientRulesView(
            limits.timing().tickRateHz(),
            limits.movement().maxUnitsPerMs(),
            limits.maxUnitsPerTick(),
            limits.movement().fallUnitsPerTick(),
            limits.weapon().cooldownTicks(),
            limits.weapon().ammoCapacity(),
            limits.weapon().reloadTicks(),
            limits.timing().maxRewindTicks(),
            limits.vitality().hitboxHalfWidth(),
            limits.vitality().hitboxHalfHeight());
    }
}
