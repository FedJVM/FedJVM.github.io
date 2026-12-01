// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage.inmemory;

import com.keystone.domain.economy.CrossSiteWallet;
import com.keystone.domain.economy.InventoryResource;
import com.keystone.domain.economy.RoyaltyEntry;
import com.keystone.domain.economy.TradeResource;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.identity.TradeId;
import com.keystone.storage.EconomyLedger;
import com.keystone.storage.OptimisticLockConflict;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

@InMemoryInfrastructure
public class InMemoryEconomyLedger implements EconomyLedger {
    private record LedgerTables(
        Map<PlayerId, InventoryResource> inventories,
        Map<TenantId, CrossSiteWallet> wallets,
        Map<TradeId, TradeResource> trades,
        List<RoyaltyEntry> royalties,
        Set<MatchId> settledMatches
    ) {
        static LedgerTables empty() {
            return new LedgerTables(new HashMap<>(), new HashMap<>(), new HashMap<>(), new ArrayList<>(), new HashSet<>());
        }

        LedgerTables copy() {
            return new LedgerTables(new HashMap<>(inventories), new HashMap<>(wallets), new HashMap<>(trades),
                new ArrayList<>(royalties), new HashSet<>(settledMatches));
        }
    }

    private final ReentrantLock ledgerLock = new ReentrantLock(true);
    private LedgerTables tables = LedgerTables.empty();

    @Override
    public void saveInventory(InventoryResource inventory) {
        withLock(() -> {
            InventoryResource existing = tables.inventories().get(inventory.playerId());
            long expectedVersion = existing == null ? InventoryResource.INITIAL_LOCK_VERSION : existing.optimisticLockVersion() + 1L;
            if (inventory.optimisticLockVersion() != expectedVersion) {
                throw new OptimisticLockConflict("inventory " + inventory.playerId(), expectedVersion, inventory.optimisticLockVersion());
            }
            return tables.inventories().put(inventory.playerId(), inventory);
        });
    }

    @Override
    public Optional<InventoryResource> findInventory(PlayerId playerId) {
        return withLock(() -> Optional.ofNullable(tables.inventories().get(playerId)));
    }

    @Override
    public void saveWallet(CrossSiteWallet wallet) {
        withLock(() -> {
            CrossSiteWallet existing = tables.wallets().get(wallet.tenantId());
            long expectedVersion = existing == null ? CrossSiteWallet.INITIAL_LOCK_VERSION + 1L : existing.optimisticLockVersion() + 1L;
            if (wallet.optimisticLockVersion() != expectedVersion) {
                throw new OptimisticLockConflict("wallet " + wallet.tenantId(), expectedVersion, wallet.optimisticLockVersion());
            }
            return tables.wallets().put(wallet.tenantId(), wallet);
        });
    }

    @Override
    public Optional<CrossSiteWallet> findWallet(TenantId tenantId) {
        return withLock(() -> Optional.ofNullable(tables.wallets().get(tenantId)));
    }

    @Override
    public void saveTrade(TradeResource trade) {
        withLock(() -> tables.trades().put(trade.tradeId(), trade));
    }

    @Override
    public Optional<TradeResource> findTrade(TradeId tradeId) {
        return withLock(() -> Optional.ofNullable(tables.trades().get(tradeId)));
    }

    @Override
    public List<TradeResource> findTradesInvolving(PlayerId playerId) {
        return withLock(() -> tables.trades().values().stream().filter(trade -> trade.involves(playerId)).toList());
    }

    @Override
    public void appendRoyalty(RoyaltyEntry entry) {
        withLock(() -> tables.royalties().add(entry));
    }

    @Override
    public List<RoyaltyEntry> findRoyalties(TenantId tenantId) {
        return withLock(() -> tables.royalties().stream().filter(entry -> entry.tenantId().equals(tenantId)).toList());
    }

    @Override
    public boolean markMatchSettled(MatchId matchId) {
        return withLock(() -> tables.settledMatches().add(matchId));
    }

    @Override
    public <T> T executeInTransaction(Supplier<T> transactionalWork) {
        return withLock(() -> {
            LedgerTables snapshot = tables.copy();
            try {
                return transactionalWork.get();
            } catch (RuntimeException failure) {
                tables = snapshot;
                throw failure;
            }
        });
    }

    private <T> T withLock(Supplier<T> work) {
        ledgerLock.lock();
        try {
            return work.get();
        } finally {
            ledgerLock.unlock();
        }
    }
}
