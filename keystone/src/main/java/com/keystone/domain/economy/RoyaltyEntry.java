// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.economy;

import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.TenantId;

import java.time.Instant;
import java.util.Objects;

public record RoyaltyEntry(
    TenantId tenantId,
    MatchId matchId,
    int playersBrought,
    LedgerUnits rewardBase,
    LedgerUnits royalty,
    Instant creditedAt
) {
    public RoyaltyEntry {
        Objects.requireNonNull(tenantId, "tenantId required");
        Objects.requireNonNull(matchId, "matchId required");
        Objects.requireNonNull(rewardBase, "rewardBase required");
        Objects.requireNonNull(royalty, "royalty required");
        Objects.requireNonNull(creditedAt, "creditedAt required");
    }
}
