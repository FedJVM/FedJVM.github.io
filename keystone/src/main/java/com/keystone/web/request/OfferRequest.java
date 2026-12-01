// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.economy.ItemLedger;
import com.keystone.domain.economy.LedgerUnits;
import com.keystone.domain.economy.TradeOffer;
import com.keystone.domain.identity.ItemId;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public record OfferRequest(Long currencyUnits, Map<String, Long> items) {
    static TradeOffer liftOrNothing(OfferRequest request) {
        if (request == null) {
            return TradeOffer.NOTHING;
        }
        Map<ItemId, Long> quantities = new HashMap<>();
        Optional.ofNullable(request.items).orElse(Map.of()).forEach((itemId, quantity) -> quantities.put(ItemId.of(itemId), quantity));
        return new TradeOffer(new LedgerUnits(Optional.ofNullable(request.currencyUnits).orElse(0L)), new ItemLedger(quantities));
    }
}
