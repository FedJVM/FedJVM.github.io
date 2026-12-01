// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.social;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record SkillRating(int mmr) {
    public static final int MIN_MMR = 0;
    public static final int MAX_MMR = 5_000;
    public static final SkillRating NEWCOMER = new SkillRating(1_500);

    public SkillRating {
        int requested = mmr;
        Constraints.require(requested >= MIN_MMR && requested <= MAX_MMR, RuleId.SKILL_RATING_RANGE,
            () -> "MMR must be within [%d, %d] but was %d".formatted(MIN_MMR, MAX_MMR, requested));
    }

    public int distanceTo(SkillRating other) {
        return Math.abs(mmr - other.mmr);
    }
}
