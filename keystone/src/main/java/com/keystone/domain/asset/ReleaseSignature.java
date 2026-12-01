// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record ReleaseSignature(String value) {
    public ReleaseSignature {
        Constraints.requirePresent(value, "releaseSignature");
        Constraints.require(!value.isBlank(), RuleId.REQUIRED_FIELD, () -> "release signature must not be blank");
    }

    @Override
    public String toString() {
        return value;
    }
}
