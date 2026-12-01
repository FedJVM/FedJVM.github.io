// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.config.KeystoneProperties;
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
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RulesetDefaults {
    private static final float DEFAULT_FALL_UNITS_PER_TICK = 0.5f;
    private static final int DEFAULT_COOLDOWN_TICKS = 4;
    private static final int DEFAULT_DAMAGE_POINTS = 25;
    private static final int DEFAULT_AMMO_CAPACITY = 12;
    private static final int DEFAULT_RELOAD_TICKS = 96;
    private static final float DEFAULT_SHOT_RANGE_UNITS = 500f;
    private static final int DEFAULT_MAX_HEALTH_POINTS = 100;
    private static final float DEFAULT_HITBOX_HALF_WIDTH = 0.6f;
    private static final float DEFAULT_HITBOX_HALF_HEIGHT = 1.0f;
    private static final int DEFAULT_MIN_PLAYERS = 2;
    private static final int DEFAULT_MAX_PLAYERS = 8;
    private static final int DEFAULT_MATCH_SECONDS = 300;
    private static final float DEFAULT_MIN_GRAVITY = 0.5f;
    private static final float DEFAULT_MAX_GRAVITY = 2.0f;
    private static final int DEFAULT_MIN_MATCH_SECONDS = 60;
    private static final int DEFAULT_MAX_MATCH_SECONDS = 1_800;
    private static final float DEFAULT_PERCEPTION_RANGE_UNITS = 80f;
    private static final long DEFAULT_PARTICIPATION_REWARD = 50L;
    private static final long DEFAULT_ELIMINATION_REWARD = 100L;
    private static final long DEFAULT_WINNER_BONUS = 150L;
    private static final float DEFAULT_ARENA_HALF_SIZE = 200f;
    private static final float DEFAULT_SPAWN_SPACING = 10f;

    private final RulesetLimits platformDefaults;

    public RulesetDefaults(KeystoneProperties properties) {
        KeystoneProperties.Simulation simulation = properties.simulation();
        this.platformDefaults = new RulesetLimits(
            new TimingRules(simulation.tickRateHz(), simulation.maxRewindTicks()),
            new MovementRules(simulation.maxUnitsPerMs(), DEFAULT_FALL_UNITS_PER_TICK),
            new WeaponRules(DEFAULT_COOLDOWN_TICKS, DEFAULT_DAMAGE_POINTS, DEFAULT_AMMO_CAPACITY, DEFAULT_RELOAD_TICKS, DEFAULT_SHOT_RANGE_UNITS),
            new VitalityRules(DEFAULT_MAX_HEALTH_POINTS, DEFAULT_HITBOX_HALF_WIDTH, DEFAULT_HITBOX_HALF_HEIGHT),
            new MatchFormat(DEFAULT_MIN_PLAYERS, DEFAULT_MAX_PLAYERS, DEFAULT_MATCH_SECONDS),
            new PartnerTweakBounds(DEFAULT_MIN_GRAVITY, DEFAULT_MAX_GRAVITY, DEFAULT_MIN_MATCH_SECONDS, DEFAULT_MAX_MATCH_SECONDS),
            new PerceptionRules(DEFAULT_PERCEPTION_RANGE_UNITS),
            new RewardPolicy(
                new LedgerUnits(DEFAULT_PARTICIPATION_REWARD),
                new LedgerUnits(DEFAULT_ELIMINATION_REWARD),
                new LedgerUnits(DEFAULT_WINNER_BONUS)),
            new ArenaLayout(DEFAULT_ARENA_HALF_SIZE, DEFAULT_SPAWN_SPACING, List.of()));
    }

    public RulesetLimits platformDefaults() {
        return platformDefaults;
    }
}
