// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.identity.PlayerId;
import com.keystone.governor.economy.TradeProposal;

public record TradeRequest(String counterpartyId, OfferRequest offered, OfferRequest requested) {
    public TradeProposal lift() {
        return new TradeProposal(PlayerId.of(counterpartyId), OfferRequest.liftOrNothing(offered), OfferRequest.liftOrNothing(requested));
    }
}
