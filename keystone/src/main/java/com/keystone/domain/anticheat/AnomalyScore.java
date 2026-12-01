// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.anticheat;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record AnomalyScore(float value) {
    public static final AnomalyScore CERTAIN = new AnomalyScore(1.0f);

    public AnomalyScore {
        Constraints.requireUnitInterval(value, RuleId.SCORE_RANGE, "anomalyScore");
    }

    public boolean isAtLeast(float threshold) {
        return value >= threshold;
    }
}
