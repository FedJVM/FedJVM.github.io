// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record DisplayName(String value) {
    public static final int MIN_LENGTH = 3;
    public static final int MAX_LENGTH = 64;

    public DisplayName {
        Constraints.requirePresent(value, "name");
        String candidate = value;
        Constraints.require(
            candidate.length() >= MIN_LENGTH && candidate.length() <= MAX_LENGTH && candidate.strip().equals(candidate)
                && candidate.chars().noneMatch(Character::isISOControl),
            RuleId.DISPLAY_NAME_FORMAT,
            () -> "name must be %d-%d printable characters without surrounding spaces".formatted(MIN_LENGTH, MAX_LENGTH));
    }

    @Override
    public String toString() {
        return value;
    }
}
