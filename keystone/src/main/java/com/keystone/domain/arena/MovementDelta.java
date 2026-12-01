// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Objects;

public record MovementDelta(Vector3 displacement, MovementBudget budget) {
    public MovementDelta {
        Objects.requireNonNull(displacement, "displacement required");
        Objects.requireNonNull(budget, "budget required");
        float distance = displacement.length();
        Constraints.require(distance <= budget.maxUnitsPerTick(), RuleId.MOVEMENT_SPEED_LIMIT,
            () -> "moved %.3f units in one tick, limit is %.3f".formatted(distance, budget.maxUnitsPerTick()));
    }

    public static MovementDelta stationary(MovementBudget budget) {
        return new MovementDelta(Vector3.ZERO, budget);
    }

    public float speedRatio() {
        return displacement.length() / budget.maxUnitsPerTick();
    }
}
