// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

public final class PlatformCeilings {
    public static final float MAX_UNITS_PER_MS = 5.0f;
    public static final float MAX_FALL_UNITS_PER_TICK = 50.0f;
    public static final int MIN_TICK_RATE_HZ = 10;
    public static final int MAX_TICK_RATE_HZ = 128;
    public static final double MAX_REWIND_SECONDS = 0.5;
    public static final int MAX_COOLDOWN_TICKS = 1_024;
    public static final int MAX_HEALTH_POINTS = 10_000;
    public static final int MAX_AMMO_CAPACITY = 1_000;
    public static final int MAX_RELOAD_TICKS = 1_024;
    public static final float MAX_SHOT_RANGE_UNITS = 5_000f;
    public static final float MAX_HITBOX_HALF_EXTENT_UNITS = 25f;
    public static final int MAX_PLAYERS_PER_MATCH = 64;
    public static final int MIN_PLAYERS_PER_MATCH = 2;
    public static final float MIN_GRAVITY_MULTIPLIER = 0.25f;
    public static final float MAX_GRAVITY_MULTIPLIER = 4.0f;
    public static final int MIN_MATCH_SECONDS = 30;
    public static final int MAX_MATCH_SECONDS = 3_600;
    public static final float MAX_PERCEPTION_RANGE_UNITS = 5_000f;
    public static final long MAX_REWARD_UNITS = 1_000_000L;
    public static final float MAX_ARENA_HALF_SIZE_UNITS = 5_000f;
    public static final int MAX_WALLS = 256;

    private PlatformCeilings() {}
}
