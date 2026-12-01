// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.rules;

import java.util.Objects;

public record Rejection(RuleId rule, String detail) {
    public Rejection {
        Objects.requireNonNull(rule, "rule required");
        Objects.requireNonNull(detail, "detail required");
    }

    public ConstraintLevel level() {
        return rule.level();
    }
}
