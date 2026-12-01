// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.economy;

import com.keystone.domain.identity.TradeId;

import java.util.Objects;

public sealed interface EscrowState permits EscrowState.Unlocked, EscrowState.InEscrow {
    Unlocked UNLOCKED = new Unlocked();

    record Unlocked() implements EscrowState {}

    record InEscrow(TradeId tradeId) implements EscrowState {
        public InEscrow {
            Objects.requireNonNull(tradeId, "tradeId required");
        }
    }
}
