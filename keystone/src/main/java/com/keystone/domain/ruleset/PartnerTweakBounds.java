// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

public record PartnerTweakBounds(
    float minGravityMultiplier,
    float maxGravityMultiplier,
    int minMatchDurationSeconds,
    int maxMatchDurationSeconds
) {
    public PartnerTweakBounds {
        RulesetBounds.requireWithin(minGravityMultiplier, PlatformCeilings.MIN_GRAVITY_MULTIPLIER, PlatformCeilings.MAX_GRAVITY_MULTIPLIER, "minGravityMultiplier");
        RulesetBounds.requireWithin(maxGravityMultiplier, PlatformCeilings.MIN_GRAVITY_MULTIPLIER, PlatformCeilings.MAX_GRAVITY_MULTIPLIER, "maxGravityMultiplier");
        RulesetBounds.requireConsistent(minGravityMultiplier <= maxGravityMultiplier, "gravity bounds are inverted");
        RulesetBounds.requireWithin(minMatchDurationSeconds, PlatformCeilings.MIN_MATCH_SECONDS, PlatformCeilings.MAX_MATCH_SECONDS, "minMatchDurationSeconds");
        RulesetBounds.requireWithin(maxMatchDurationSeconds, PlatformCeilings.MIN_MATCH_SECONDS, PlatformCeilings.MAX_MATCH_SECONDS, "maxMatchDurationSeconds");
        RulesetBounds.requireConsistent(minMatchDurationSeconds <= maxMatchDurationSeconds, "match duration bounds are inverted");
    }

    public float clampGravity(float requestedMultiplier) {
        return Math.clamp(requestedMultiplier, minGravityMultiplier, maxGravityMultiplier);
    }

    public int clampMatchDuration(int requestedSeconds) {
        return Math.clamp(requestedSeconds, minMatchDurationSeconds, maxMatchDurationSeconds);
    }

    public boolean allowsGravity(float multiplier) {
        return multiplier >= minGravityMultiplier && multiplier <= maxGravityMultiplier;
    }

    public boolean allowsMatchDuration(int seconds) {
        return seconds >= minMatchDurationSeconds && seconds <= maxMatchDurationSeconds;
    }
}
