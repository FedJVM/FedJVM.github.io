// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

public record MatchFormat(int minPlayers, int maxPlayers, int defaultDurationSeconds) {
    public MatchFormat {
        RulesetBounds.requireWithin(minPlayers, PlatformCeilings.MIN_PLAYERS_PER_MATCH, PlatformCeilings.MAX_PLAYERS_PER_MATCH, "minPlayers");
        RulesetBounds.requireWithin(maxPlayers, PlatformCeilings.MIN_PLAYERS_PER_MATCH, PlatformCeilings.MAX_PLAYERS_PER_MATCH, "maxPlayers");
        RulesetBounds.requireConsistent(minPlayers <= maxPlayers, "minPlayers must not exceed maxPlayers");
        RulesetBounds.requireWithin(defaultDurationSeconds, PlatformCeilings.MIN_MATCH_SECONDS, PlatformCeilings.MAX_MATCH_SECONDS, "defaultDurationSeconds");
    }
}
