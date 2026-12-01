// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.anticheat.VerdictThresholds;

import static com.keystone.domain.rules.Constraints.requirePresent;

public record PolicyRequest(Float watchThreshold, Float quarantineThreshold, Integer rejectionsBeforeQuarantine) {
    public VerdictThresholds liftThresholds() {
        return new VerdictThresholds(requirePresent(watchThreshold, "watchThreshold"), requirePresent(quarantineThreshold, "quarantineThreshold"));
    }

    public int liftRejectionsBeforeQuarantine() {
        return requirePresent(rejectionsBeforeQuarantine, "rejectionsBeforeQuarantine");
    }
}
