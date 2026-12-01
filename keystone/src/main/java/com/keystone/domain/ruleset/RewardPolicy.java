// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

import com.keystone.domain.arena.MatchOutcome;
import com.keystone.domain.arena.Placement;
import com.keystone.domain.economy.LedgerUnits;
import com.keystone.domain.identity.PlayerId;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public record RewardPolicy(LedgerUnits participation, LedgerUnits perElimination, LedgerUnits winnerBonus) {
    public RewardPolicy {
        Objects.requireNonNull(participation, "participation required");
        Objects.requireNonNull(perElimination, "perElimination required");
        Objects.requireNonNull(winnerBonus, "winnerBonus required");
        RulesetBounds.requireWithin(participation.amount(), 0, PlatformCeilings.MAX_REWARD_UNITS, "participation");
        RulesetBounds.requireWithin(perElimination.amount(), 0, PlatformCeilings.MAX_REWARD_UNITS, "perElimination");
        RulesetBounds.requireWithin(winnerBonus.amount(), 0, PlatformCeilings.MAX_REWARD_UNITS, "winnerBonus");
    }

    public Map<PlayerId, LedgerUnits> rewardsFor(MatchOutcome outcome) {
        Map<PlayerId, LedgerUnits> rewards = new HashMap<>();
        for (Placement placement : outcome.placements()) {
            LedgerUnits eliminationReward = new LedgerUnits(Math.multiplyExact(perElimination.amount(), placement.eliminations()));
            LedgerUnits placementReward = placement.isWinner() ? winnerBonus : LedgerUnits.ZERO;
            rewards.put(placement.playerId(), participation.add(eliminationReward).add(placementReward));
        }
        return Map.copyOf(rewards);
    }
}
