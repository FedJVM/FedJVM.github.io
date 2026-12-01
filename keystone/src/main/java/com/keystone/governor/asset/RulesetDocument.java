// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.domain.economy.LedgerUnits;
import com.keystone.domain.ruleset.ArenaLayout;
import com.keystone.domain.ruleset.MatchFormat;
import com.keystone.domain.ruleset.MovementRules;
import com.keystone.domain.ruleset.PartnerTweakBounds;
import com.keystone.domain.ruleset.PerceptionRules;
import com.keystone.domain.ruleset.RewardPolicy;
import com.keystone.domain.ruleset.RulesetLimits;
import com.keystone.domain.ruleset.TimingRules;
import com.keystone.domain.ruleset.VitalityRules;
import com.keystone.domain.ruleset.WeaponRules;

import java.util.List;
import java.util.Optional;

public record RulesetDocument(
    Integer tickRateHz,
    Integer maxRewindTicks,
    Float maxUnitsPerMs,
    Float fallUnitsPerTick,
    Integer weaponCooldownTicks,
    Integer hitDamagePoints,
    Integer ammoCapacity,
    Integer reloadTicks,
    Float shotRangeUnits,
    Integer maxHealthPoints,
    Float hitboxHalfWidth,
    Float hitboxHalfHeight,
    Integer minPlayers,
    Integer maxPlayers,
    Integer defaultMatchDurationSeconds,
    Float minGravityMultiplier,
    Float maxGravityMultiplier,
    Integer minMatchDurationSeconds,
    Integer maxMatchDurationSeconds,
    Float perceptionRangeUnits,
    Long participationReward,
    Long eliminationReward,
    Long winnerBonus,
    Float arenaHalfSizeUnits,
    Float spawnSpacingUnits,
    List<WallDocument> walls
) {
    public static RulesetDocument from(RulesetLimits limits) {
        return new RulesetDocument(
            limits.timing().tickRateHz(),
            limits.timing().maxRewindTicks(),
            limits.movement().maxUnitsPerMs(),
            limits.movement().fallUnitsPerTick(),
            limits.weapon().cooldownTicks(),
            limits.weapon().damagePoints(),
            limits.weapon().ammoCapacity(),
            limits.weapon().reloadTicks(),
            limits.weapon().shotRangeUnits(),
            limits.vitality().maxHealthPoints(),
            limits.vitality().hitboxHalfWidth(),
            limits.vitality().hitboxHalfHeight(),
            limits.format().minPlayers(),
            limits.format().maxPlayers(),
            limits.format().defaultDurationSeconds(),
            limits.partnerBounds().minGravityMultiplier(),
            limits.partnerBounds().maxGravityMultiplier(),
            limits.partnerBounds().minMatchDurationSeconds(),
            limits.partnerBounds().maxMatchDurationSeconds(),
            limits.perception().perceptionRangeUnits(),
            limits.rewards().participation().amount(),
            limits.rewards().perElimination().amount(),
            limits.rewards().winnerBonus().amount(),
            limits.layout().halfSizeUnits(),
            limits.layout().spawnSpacingUnits(),
            limits.layout().walls().stream().map(WallDocument::from).toList());
    }

    public RulesetLimits toLimits(RulesetLimits defaults) {
        return new RulesetLimits(
            new TimingRules(
                or(tickRateHz, defaults.timing().tickRateHz()),
                or(maxRewindTicks, defaults.timing().maxRewindTicks())),
            new MovementRules(
                or(maxUnitsPerMs, defaults.movement().maxUnitsPerMs()),
                or(fallUnitsPerTick, defaults.movement().fallUnitsPerTick())),
            new WeaponRules(
                or(weaponCooldownTicks, defaults.weapon().cooldownTicks()),
                or(hitDamagePoints, defaults.weapon().damagePoints()),
                or(ammoCapacity, defaults.weapon().ammoCapacity()),
                or(reloadTicks, defaults.weapon().reloadTicks()),
                or(shotRangeUnits, defaults.weapon().shotRangeUnits())),
            new VitalityRules(
                or(maxHealthPoints, defaults.vitality().maxHealthPoints()),
                or(hitboxHalfWidth, defaults.vitality().hitboxHalfWidth()),
                or(hitboxHalfHeight, defaults.vitality().hitboxHalfHeight())),
            new MatchFormat(
                or(minPlayers, defaults.format().minPlayers()),
                or(maxPlayers, defaults.format().maxPlayers()),
                or(defaultMatchDurationSeconds, defaults.format().defaultDurationSeconds())),
            new PartnerTweakBounds(
                or(minGravityMultiplier, defaults.partnerBounds().minGravityMultiplier()),
                or(maxGravityMultiplier, defaults.partnerBounds().maxGravityMultiplier()),
                or(minMatchDurationSeconds, defaults.partnerBounds().minMatchDurationSeconds()),
                or(maxMatchDurationSeconds, defaults.partnerBounds().maxMatchDurationSeconds())),
            new PerceptionRules(or(perceptionRangeUnits, defaults.perception().perceptionRangeUnits())),
            new RewardPolicy(
                new LedgerUnits(or(participationReward, defaults.rewards().participation().amount())),
                new LedgerUnits(or(eliminationReward, defaults.rewards().perElimination().amount())),
                new LedgerUnits(or(winnerBonus, defaults.rewards().winnerBonus().amount()))),
            new ArenaLayout(
                or(arenaHalfSizeUnits, defaults.layout().halfSizeUnits()),
                or(spawnSpacingUnits, defaults.layout().spawnSpacingUnits()),
                Optional.ofNullable(walls)
                    .map(documents -> documents.stream().map(WallDocument::toHitbox).toList())
                    .orElse(defaults.layout().walls())));
    }

    private static <T> T or(T requested, T fallback) {
        return requested != null ? requested : fallback;
    }
}
