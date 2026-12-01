// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.economy;

import com.keystone.domain.identity.PlayerId;

import java.time.Instant;
import java.util.Objects;

public sealed interface TradeState permits TradeState.Open, TradeState.Settled, TradeState.Cancelled {
    record Open(Instant openedAt) implements TradeState {
        public Open {
            Objects.requireNonNull(openedAt, "openedAt required");
        }
    }

    record Settled(Instant settledAt) implements TradeState {
        public Settled {
            Objects.requireNonNull(settledAt, "settledAt required");
        }
    }

    record Cancelled(PlayerId cancelledBy, Instant cancelledAt) implements TradeState {
        public Cancelled {
            Objects.requireNonNull(cancelledBy, "cancelledBy required");
            Objects.requireNonNull(cancelledAt, "cancelledAt required");
        }
    }
}
