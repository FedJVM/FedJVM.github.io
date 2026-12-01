// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.economy;

import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.TradeId;
import com.keystone.domain.mutation.DescribesState;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Objects;

public record InventoryResource(
    PlayerId playerId,
    ItemLedger items,
    LedgerUnits currency,
    PlayerOrigin origin,
    EscrowState escrow,
    long optimisticLockVersion
) implements DescribesState {
    public static final long INITIAL_LOCK_VERSION = 0L;

    public InventoryResource {
        Objects.requireNonNull(playerId, "playerId required");
        Objects.requireNonNull(items, "items required");
        Objects.requireNonNull(currency, "currency required");
        Objects.requireNonNull(origin, "origin required");
        Objects.requireNonNull(escrow, "escrow required");
    }

    public static InventoryResource open(PlayerId playerId, ItemLedger startingItems, LedgerUnits startingBalance, PlayerOrigin origin) {
        return new InventoryResource(playerId, startingItems, startingBalance, origin, EscrowState.UNLOCKED, INITIAL_LOCK_VERSION);
    }

    public boolean isEscrowLocked() {
        return escrow instanceof EscrowState.InEscrow;
    }

    public boolean owns(TradeOffer offer) {
        return currency.covers(offer.currency()) && items.covers(offer.items());
    }

    public InventoryResource credit(TradeOffer reward) {
        return next(items.plus(reward.items()), currency.add(reward.currency()), escrow);
    }

    public InventoryResource lockForTrade(TradeId tradeId, TradeOffer offered) {
        Constraints.require(!isEscrowLocked(), RuleId.ESCROW_STATE, () -> playerId + " already has a trade in escrow");
        Constraints.require(owns(offered), RuleId.TRADE_FUNDS, () -> playerId + " does not own the offered goods");
        return next(items, currency, new EscrowState.InEscrow(tradeId));
    }

    public InventoryResource releaseEscrow(TradeId tradeId) {
        requireEscrowedFor(tradeId);
        return next(items, currency, EscrowState.UNLOCKED);
    }

    public InventoryResource settleEscrowedTrade(TradeId tradeId, TradeOffer given, TradeOffer received) {
        requireEscrowedFor(tradeId);
        return exchanged(given, received, EscrowState.UNLOCKED);
    }

    public InventoryResource exchange(TradeOffer given, TradeOffer received) {
        requireUnlocked();
        return exchanged(given, received, escrow);
    }

    public void requireUnlocked() {
        Constraints.require(!isEscrowLocked(), RuleId.ESCROW_STATE, () -> playerId + " has a trade locked in escrow");
    }

    @Override
    public String describeState() {
        return "Inventory@v" + optimisticLockVersion + "[" + currency.amount() + " units, " + escrow.getClass().getSimpleName() + "]";
    }

    private void requireEscrowedFor(TradeId tradeId) {
        if (!(escrow instanceof EscrowState.InEscrow inEscrow) || !inEscrow.tradeId().equals(tradeId)) {
            throw new ConstraintViolation(RuleId.ESCROW_STATE, playerId + " is not in escrow for trade " + tradeId);
        }
    }

    private InventoryResource exchanged(TradeOffer given, TradeOffer received, EscrowState nextEscrow) {
        Constraints.require(owns(given), RuleId.TRADE_FUNDS, () -> playerId + " does not own the goods to hand over");
        return next(items.minus(given.items()).plus(received.items()),
            currency.subtract(given.currency()).add(received.currency()), nextEscrow);
    }

    private InventoryResource next(ItemLedger nextItems, LedgerUnits nextCurrency, EscrowState nextEscrow) {
        return new InventoryResource(playerId, nextItems, nextCurrency, origin, nextEscrow, optimisticLockVersion + 1L);
    }
}
