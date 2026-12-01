// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.economy;

import com.keystone.domain.economy.TradeOffer;
import com.keystone.domain.economy.TradeResource;

import java.util.Map;
import java.util.TreeMap;

public record TradeView(
    String tradeId,
    String initiatorId,
    String counterpartyId,
    OfferView offered,
    OfferView requested,
    String state
) {
    public record OfferView(long currencyUnits, Map<String, Long> items) {
        static OfferView of(TradeOffer offer) {
            Map<String, Long> items = new TreeMap<>();
            offer.items().quantities().forEach((itemId, quantity) -> items.put(itemId.value(), quantity));
            return new OfferView(offer.currency().amount(), items);
        }
    }

    public static TradeView of(TradeResource trade) {
        return new TradeView(
            trade.tradeId().value(),
            trade.initiator().value(),
            trade.counterparty().value(),
            OfferView.of(trade.offered()),
            OfferView.of(trade.requested()),
            trade.describeState());
    }
}
