// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.economy;

import com.keystone.domain.identity.TenantId;
import com.keystone.domain.mutation.DescribesState;

import java.util.Objects;

public record CrossSiteWallet(
    TenantId tenantId,
    LedgerUnits accumulatedRoyaltyUnits,
    long settledMatchesCount,
    long optimisticLockVersion
) implements DescribesState {
    public static final long INITIAL_LOCK_VERSION = 0L;

    public CrossSiteWallet {
        Objects.requireNonNull(tenantId, "tenantId required");
        Objects.requireNonNull(accumulatedRoyaltyUnits, "accumulatedRoyaltyUnits required");
    }

    public static CrossSiteWallet open(TenantId tenantId) {
        return new CrossSiteWallet(tenantId, LedgerUnits.ZERO, 0L, INITIAL_LOCK_VERSION);
    }

    public CrossSiteWallet creditRoyalty(LedgerUnits royalty) {
        return new CrossSiteWallet(
            tenantId, accumulatedRoyaltyUnits.add(royalty), settledMatchesCount + 1L, optimisticLockVersion + 1L);
    }

    @Override
    public String describeState() {
        return "Wallet@v" + optimisticLockVersion + "[" + accumulatedRoyaltyUnits.amount() + " units]";
    }
}
