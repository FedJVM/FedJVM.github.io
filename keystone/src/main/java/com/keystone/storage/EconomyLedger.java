// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.economy.CrossSiteWallet;
import com.keystone.domain.economy.InventoryResource;
import com.keystone.domain.economy.RoyaltyEntry;
import com.keystone.domain.economy.TradeResource;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.identity.TradeId;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public interface EconomyLedger {
    void saveInventory(InventoryResource inventory);

    Optional<InventoryResource> findInventory(PlayerId playerId);

    void saveWallet(CrossSiteWallet wallet);

    Optional<CrossSiteWallet> findWallet(TenantId tenantId);

    void saveTrade(TradeResource trade);

    Optional<TradeResource> findTrade(TradeId tradeId);

    List<TradeResource> findTradesInvolving(PlayerId playerId);

    void appendRoyalty(RoyaltyEntry entry);

    List<RoyaltyEntry> findRoyalties(TenantId tenantId);

    boolean markMatchSettled(MatchId matchId);

    <T> T executeInTransaction(Supplier<T> transactionalWork);
}
