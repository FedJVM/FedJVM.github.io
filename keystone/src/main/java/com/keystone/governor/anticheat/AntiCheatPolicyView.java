// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.anticheat;

import com.keystone.domain.anticheat.AntiCheatPolicy;

public record AntiCheatPolicyView(
    int version,
    float watchThreshold,
    float quarantineThreshold,
    int rejectionsBeforeQuarantine,
    float collusionWeightPerIncident
) {
    public static AntiCheatPolicyView of(AntiCheatPolicy policy) {
        return new AntiCheatPolicyView(
            policy.version(),
            policy.thresholds().watchThreshold(),
            policy.thresholds().quarantineThreshold(),
            policy.rejectionsBeforeQuarantine(),
            policy.collusionWeightPerIncident());
    }
}
