// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor;

import com.keystone.domain.rules.Rejection;

public record RejectionView(String ruleId, String level, String detail) {
    public static RejectionView of(Rejection rejection) {
        return new RejectionView(rejection.rule().name(), rejection.level().name(), rejection.detail());
    }
}
