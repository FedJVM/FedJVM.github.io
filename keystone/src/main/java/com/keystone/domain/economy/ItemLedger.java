// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.economy;

import com.keystone.domain.identity.ItemId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.HashMap;
import java.util.Map;

public record ItemLedger(Map<ItemId, Long> quantities) {
    public static final ItemLedger EMPTY = new ItemLedger(Map.of());

    public ItemLedger {
        Map<ItemId, Long> positiveOnly = new HashMap<>();
        quantities.forEach((itemId, quantity) -> {
            Constraints.require(quantity != null && quantity >= 0L, RuleId.ITEM_QUANTITY_NON_NEGATIVE,
                () -> "item " + itemId + " quantity must not be negative");
            if (quantity > 0L) {
                positiveOnly.put(itemId, quantity);
            }
        });
        quantities = Map.copyOf(positiveOnly);
    }

    public static ItemLedger of(ItemId itemId, long quantity) {
        return new ItemLedger(Map.of(itemId, quantity));
    }

    public long quantityOf(ItemId itemId) {
        return quantities.getOrDefault(itemId, 0L);
    }

    public boolean covers(ItemLedger requested) {
        return requested.quantities.entrySet().stream()
            .allMatch(entry -> quantityOf(entry.getKey()) >= entry.getValue());
    }

    public ItemLedger plus(ItemLedger added) {
        Map<ItemId, Long> combined = new HashMap<>(quantities);
        added.quantities.forEach((itemId, quantity) -> combined.merge(itemId, quantity, Math::addExact));
        return new ItemLedger(combined);
    }

    public ItemLedger minus(ItemLedger removed) {
        Map<ItemId, Long> remaining = new HashMap<>(quantities);
        removed.quantities.forEach((itemId, quantity) -> remaining.put(itemId, quantityOf(itemId) - quantity));
        return new ItemLedger(remaining);
    }

    public boolean isEmpty() {
        return quantities.isEmpty();
    }
}
