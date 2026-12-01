// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

import java.time.Duration;

public record TimingRules(int tickRateHz, int maxRewindTicks) {
    private static final float MILLIS_PER_SECOND = 1_000f;
    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    public TimingRules {
        RulesetBounds.requireWithin(tickRateHz, PlatformCeilings.MIN_TICK_RATE_HZ, PlatformCeilings.MAX_TICK_RATE_HZ, "tickRateHz");
        RulesetBounds.requireWithin(maxRewindTicks, 0, PlatformCeilings.MAX_TICK_RATE_HZ, "maxRewindTicks");
        int rewindCeiling = (int) Math.floor(tickRateHz * PlatformCeilings.MAX_REWIND_SECONDS);
        RulesetBounds.requireConsistent(maxRewindTicks <= rewindCeiling,
            "maxRewindTicks %d exceeds %s seconds at %d Hz (%d ticks)"
                .formatted(maxRewindTicks, PlatformCeilings.MAX_REWIND_SECONDS, tickRateHz, rewindCeiling));
    }

    public float tickDurationMs() {
        return MILLIS_PER_SECOND / tickRateHz;
    }

    public Duration tickInterval() {
        return Duration.ofNanos(NANOS_PER_SECOND / tickRateHz);
    }

    public long ticksIn(int seconds) {
        return (long) seconds * tickRateHz;
    }
}
