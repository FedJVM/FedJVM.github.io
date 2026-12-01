// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.domain.ruleset.GameRuleset;

public record RulesetView(String rulesetId, String gameId, int version, String stage, RulesetDocument limits) {
    public static RulesetView of(GameRuleset ruleset) {
        return new RulesetView(
            ruleset.rulesetId().value(), ruleset.gameId().value(), ruleset.version(),
            ruleset.getClass().getSimpleName(), RulesetDocument.from(ruleset.limits()));
    }
}
