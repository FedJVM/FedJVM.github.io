// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

import java.util.Objects;

public record RulesetLimits(
    TimingRules timing,
    MovementRules movement,
    WeaponRules weapon,
    VitalityRules vitality,
    MatchFormat format,
    PartnerTweakBounds partnerBounds,
    PerceptionRules perception,
    RewardPolicy rewards,
    ArenaLayout layout
) {
    public RulesetLimits {
        Objects.requireNonNull(timing, "timing required");
        Objects.requireNonNull(movement, "movement required");
        Objects.requireNonNull(weapon, "weapon required");
        Objects.requireNonNull(vitality, "vitality required");
        Objects.requireNonNull(format, "format required");
        Objects.requireNonNull(partnerBounds, "partnerBounds required");
        Objects.requireNonNull(perception, "perception required");
        Objects.requireNonNull(rewards, "rewards required");
        Objects.requireNonNull(layout, "layout required");
        RulesetBounds.requireConsistent(weapon.damagePoints() <= vitality.maxHealthPoints(),
            "damagePoints must not exceed maxHealthPoints");
        RulesetBounds.requireConsistent(partnerBounds.allowsMatchDuration(format.defaultDurationSeconds()),
            "defaultDurationSeconds must lie within the partner duration bounds");
        RulesetBounds.requireConsistent(partnerBounds.allowsGravity(1.0f),
            "partner gravity bounds must include the standard multiplier 1.0");
        RulesetBounds.requireConsistent(
            (format.maxPlayers() - 1) * layout.spawnSpacingUnits() <= layout.halfSizeUnits() * 2f,
            "maxPlayers spawn points must fit inside the arena");
    }

    public float maxUnitsPerTick() {
        return movement.maxUnitsPerMs() * timing.tickDurationMs();
    }
}
