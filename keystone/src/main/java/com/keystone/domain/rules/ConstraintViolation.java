// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.rules;

import java.util.Objects;

public final class ConstraintViolation extends RuntimeException {
    private final RuleId rule;
    private final String detail;

    public ConstraintViolation(RuleId rule, String detail) {
        super(rule.name() + ": " + detail, null, false, false);
        this.rule = Objects.requireNonNull(rule, "rule required");
        this.detail = Objects.requireNonNull(detail, "detail required");
    }

    public RuleId rule() {
        return rule;
    }

    public ConstraintLevel level() {
        return rule.level();
    }

    public String detail() {
        return detail;
    }

    public Rejection toRejection() {
        return new Rejection(rule, detail);
    }
}
