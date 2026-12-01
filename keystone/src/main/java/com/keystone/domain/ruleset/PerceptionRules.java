// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

public record PerceptionRules(float perceptionRangeUnits) {
    public PerceptionRules {
        RulesetBounds.requirePositiveWithin(perceptionRangeUnits, PlatformCeilings.MAX_PERCEPTION_RANGE_UNITS, "perceptionRangeUnits");
    }
}
