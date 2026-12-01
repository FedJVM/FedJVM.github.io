// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.economy;

import com.keystone.domain.economy.EscrowState;
import com.keystone.domain.economy.InventoryResource;
import com.keystone.domain.identity.TenantId;

import java.util.Map;
import java.util.TreeMap;

public record InventoryView(
    String playerId,
    long currencyUnits,
    Map<String, Long> items,
    String originTenantId,
    String escrowTradeId,
    long version
) {
    public static InventoryView of(InventoryResource inventory) {
        Map<String, Long> items = new TreeMap<>();
        inventory.items().quantities().forEach((itemId, quantity) -> items.put(itemId.value(), quantity));
        String escrowTradeId = inventory.escrow() instanceof EscrowState.InEscrow inEscrow ? inEscrow.tradeId().value() : null;
        return new InventoryView(
            inventory.playerId().value(),
            inventory.currency().amount(),
            items,
            inventory.origin().tenantId().map(TenantId::value).orElse(null),
            escrowTradeId,
            inventory.optimisticLockVersion());
    }
}
