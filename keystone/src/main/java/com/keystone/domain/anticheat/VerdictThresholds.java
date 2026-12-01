// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.anticheat;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record VerdictThresholds(float watchThreshold, float quarantineThreshold) {
    public VerdictThresholds {
        Constraints.requireUnitInterval(watchThreshold, RuleId.SCORE_RANGE, "watchThreshold");
        Constraints.requireUnitInterval(quarantineThreshold, RuleId.SCORE_RANGE, "quarantineThreshold");
        Constraints.require(watchThreshold < quarantineThreshold, RuleId.VERDICT_CONSISTENCY,
            () -> "watch threshold must be below quarantine threshold");
    }

    public VerdictState classify(AnomalyScore score) {
        if (score.isAtLeast(quarantineThreshold)) {
            return VerdictState.QUARANTINE;
        }
        if (score.isAtLeast(watchThreshold)) {
            return VerdictState.WATCH;
        }
        return VerdictState.CLEAN;
    }
}
