// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.anticheat;

import com.keystone.domain.mutation.DescribesState;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Objects;

public record AntiCheatPolicy(
    VerdictThresholds thresholds,
    int rejectionsBeforeQuarantine,
    float collusionWeightPerIncident,
    int version
) implements DescribesState {
    public static final int MAX_REJECTIONS_BEFORE_QUARANTINE = 1_000;

    public AntiCheatPolicy {
        Objects.requireNonNull(thresholds, "thresholds required");
        Constraints.require(rejectionsBeforeQuarantine >= 1 && rejectionsBeforeQuarantine <= MAX_REJECTIONS_BEFORE_QUARANTINE,
            RuleId.RULESET_LIMIT_RANGE, () -> "rejectionsBeforeQuarantine must be within [1, " + MAX_REJECTIONS_BEFORE_QUARANTINE + "]");
        Constraints.requireUnitInterval(collusionWeightPerIncident, RuleId.WEIGHT_RANGE, "collusionWeightPerIncident");
        Constraints.require(version >= 1, RuleId.RULESET_LIMIT_RANGE, () -> "policy versions start at 1");
    }

    public AntiCheatPolicy revise(VerdictThresholds newThresholds, int newRejectionsBeforeQuarantine) {
        return new AntiCheatPolicy(newThresholds, newRejectionsBeforeQuarantine, collusionWeightPerIncident, version + 1);
    }

    @Override
    public String describeState() {
        return "AntiCheatPolicy@v" + version;
    }
}
