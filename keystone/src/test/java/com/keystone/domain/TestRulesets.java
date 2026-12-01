// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain;

import com.keystone.domain.arena.BoundingHitbox;
import com.keystone.domain.economy.LedgerUnits;
import com.keystone.domain.identity.RulesetId;
import com.keystone.domain.ruleset.ArenaLayout;
import com.keystone.domain.ruleset.MatchFormat;
import com.keystone.domain.ruleset.MatchRules;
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

public final class TestRulesets {
    public static final int TICK_RATE_HZ = 64;
    public static final int MAX_REWIND_TICKS = 16;
    public static final int COOLDOWN_TICKS = 4;
    public static final int DAMAGE = 25;
    public static final int AMMO = 3;
    public static final int RELOAD_TICKS = 10;
    public static final int MAX_HEALTH = 100;
    public static final float PERCEPTION_RANGE = 80f;

    private TestRulesets() {}

    public static RulesetLimits limits(List<BoundingHitbox> walls) {
        return new RulesetLimits(
            new TimingRules(TICK_RATE_HZ, MAX_REWIND_TICKS),
            new MovementRules(1.25f, 0.5f),
            new WeaponRules(COOLDOWN_TICKS, DAMAGE, AMMO, RELOAD_TICKS, 500f),
            new VitalityRules(MAX_HEALTH, 0.6f, 1.0f),
            new MatchFormat(2, 8, 300),
            new PartnerTweakBounds(0.5f, 2.0f, 60, 1800),
            new PerceptionRules(PERCEPTION_RANGE),
            new RewardPolicy(new LedgerUnits(50), new LedgerUnits(100), new LedgerUnits(150)),
            new ArenaLayout(200f, 10f, walls));
    }

    public static MatchRules standard() {
        return MatchRules.from(RulesetId.of("test-rules-v1"), limits(List.of()), Optional.empty());
    }

    public static MatchRules withWalls(List<BoundingHitbox> walls) {
        return MatchRules.from(RulesetId.of("test-rules-walls"), limits(walls), Optional.empty());
    }
}
