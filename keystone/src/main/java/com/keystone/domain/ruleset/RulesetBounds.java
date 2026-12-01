// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

final class RulesetBounds {
    private RulesetBounds() {}

    static void requireWithin(double value, double minimum, double maximum, String fieldName) {
        Constraints.require(Double.isFinite(value) && value >= minimum && value <= maximum, RuleId.RULESET_LIMIT_RANGE,
            () -> "%s must be within [%s, %s] but was %s".formatted(fieldName, minimum, maximum, value));
    }

    static void requirePositiveWithin(double value, double maximum, String fieldName) {
        Constraints.require(Double.isFinite(value) && value > 0 && value <= maximum, RuleId.RULESET_LIMIT_RANGE,
            () -> "%s must be within (0, %s] but was %s".formatted(fieldName, maximum, value));
    }

    static void requireConsistent(boolean condition, String detail) {
        Constraints.require(condition, RuleId.RULESET_CONSISTENCY, () -> detail);
    }
}
