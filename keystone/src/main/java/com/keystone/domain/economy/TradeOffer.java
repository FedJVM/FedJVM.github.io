// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.economy;

import java.util.Objects;

public record TradeOffer(LedgerUnits currency, ItemLedger items) {
    public static final TradeOffer NOTHING = new TradeOffer(LedgerUnits.ZERO, ItemLedger.EMPTY);

    public TradeOffer {
        Objects.requireNonNull(currency, "currency required");
        Objects.requireNonNull(items, "items required");
    }

    public boolean isEmpty() {
        return currency.equals(LedgerUnits.ZERO) && items.isEmpty();
    }
}
