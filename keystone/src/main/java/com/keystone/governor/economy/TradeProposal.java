// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.economy;

import com.keystone.domain.economy.TradeOffer;
import com.keystone.domain.identity.PlayerId;

import java.util.Objects;

public record TradeProposal(PlayerId counterparty, TradeOffer offered, TradeOffer requested) {
    public TradeProposal {
        Objects.requireNonNull(counterparty, "counterparty required");
        Objects.requireNonNull(offered, "offered required");
        Objects.requireNonNull(requested, "requested required");
    }
}
