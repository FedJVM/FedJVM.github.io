// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.economy;

import java.time.Instant;
import java.util.List;

public record RoyaltyStatementView(
    String tenantId,
    long totalRoyaltyUnits,
    long settledMatches,
    double royaltyRate,
    List<Entry> entries
) {
    public record Entry(String matchId, int playersBrought, long rewardBaseUnits, long royaltyUnits, Instant creditedAt) {}
}
