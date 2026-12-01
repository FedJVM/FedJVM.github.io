// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record MovementBudget(float maxUnitsPerTick) {
    public MovementBudget {
        Constraints.require(Float.isFinite(maxUnitsPerTick) && maxUnitsPerTick > 0f, RuleId.RULESET_LIMIT_RANGE,
            () -> "movement budget must be positive");
    }
}
