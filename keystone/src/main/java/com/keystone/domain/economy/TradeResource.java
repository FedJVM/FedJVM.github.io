// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.economy;

import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.TradeId;
import com.keystone.domain.mutation.DescribesState;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.time.Instant;
import java.util.Objects;

public record TradeResource(
    TradeId tradeId,
    PlayerId initiator,
    PlayerId counterparty,
    TradeOffer offered,
    TradeOffer requested,
    TradeState state
) implements DescribesState {
    public TradeResource {
        Objects.requireNonNull(tradeId, "tradeId required");
        Objects.requireNonNull(initiator, "initiator required");
        Objects.requireNonNull(counterparty, "counterparty required");
        Objects.requireNonNull(offered, "offered required");
        Objects.requireNonNull(requested, "requested required");
        Objects.requireNonNull(state, "state required");
        Constraints.require(!initiator.equals(counterparty), RuleId.TRADE_PARTIES_DISTINCT,
            () -> "a player cannot trade with themselves");
        Constraints.require(!(offered.isEmpty() && requested.isEmpty()), RuleId.TRADE_PARTIES_DISTINCT,
            () -> "a trade must exchange something");
    }

    public static TradeResource open(PlayerId initiator, PlayerId counterparty, TradeOffer offered, TradeOffer requested, Instant at) {
        return new TradeResource(TradeId.generate(), initiator, counterparty, offered, requested, new TradeState.Open(at));
    }

    public boolean involves(PlayerId playerId) {
        return initiator.equals(playerId) || counterparty.equals(playerId);
    }

    public TradeResource complete(Instant at) {
        requireOpen("complete");
        return withState(new TradeState.Settled(at));
    }

    public TradeResource cancel(PlayerId cancelledBy, Instant at) {
        requireOpen("cancel");
        return withState(new TradeState.Cancelled(cancelledBy, at));
    }

    @Override
    public String describeState() {
        return state.getClass().getSimpleName();
    }

    private void requireOpen(String transitionName) {
        if (!(state instanceof TradeState.Open)) {
            throw new ConstraintViolation(RuleId.TRADE_STATE,
                "cannot " + transitionName + " trade " + tradeId + " while " + describeState());
        }
    }

    private TradeResource withState(TradeState nextState) {
        return new TradeResource(tradeId, initiator, counterparty, offered, requested, nextState);
    }
}
