// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.rules;

import java.util.function.Supplier;

public final class Constraints {
    private Constraints() {}

    public static void require(boolean condition, RuleId rule, Supplier<String> detail) {
        if (!condition) {
            throw new ConstraintViolation(rule, detail.get());
        }
    }

    public static <T> T requirePresent(T value, String fieldName) {
        if (value == null) {
            throw new ConstraintViolation(RuleId.REQUIRED_FIELD, fieldName + " is required");
        }
        return value;
    }

    public static float requireFinite(float value, String fieldName) {
        require(Float.isFinite(value), RuleId.FINITE_NUMBER, () -> fieldName + " must be finite");
        return value;
    }

    public static double requireUnitInterval(double value, RuleId rule, String fieldName) {
        require(value >= 0.0 && value <= 1.0, rule, () -> fieldName + " must be within [0, 1] but was " + value);
        return value;
    }
}
