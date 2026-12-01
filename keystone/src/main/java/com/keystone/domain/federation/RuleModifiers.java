// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.federation;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.ruleset.PlatformCeilings;

public record RuleModifiers(float gravityMultiplier, int matchDurationSeconds) {
    public static final RuleModifiers STANDARD = new RuleModifiers(1.0f, 300);

    public RuleModifiers {
        float gravity = gravityMultiplier;
        int duration = matchDurationSeconds;
        Constraints.require(Float.isFinite(gravity)
                && gravity >= PlatformCeilings.MIN_GRAVITY_MULTIPLIER && gravity <= PlatformCeilings.MAX_GRAVITY_MULTIPLIER,
            RuleId.RULE_MODIFIER_RANGE, () -> "gravityMultiplier must be within [%s, %s]"
                .formatted(PlatformCeilings.MIN_GRAVITY_MULTIPLIER, PlatformCeilings.MAX_GRAVITY_MULTIPLIER));
        Constraints.require(duration >= PlatformCeilings.MIN_MATCH_SECONDS && duration <= PlatformCeilings.MAX_MATCH_SECONDS,
            RuleId.RULE_MODIFIER_RANGE, () -> "matchDurationSeconds must be within [%d, %d]"
                .formatted(PlatformCeilings.MIN_MATCH_SECONDS, PlatformCeilings.MAX_MATCH_SECONDS));
    }
}
