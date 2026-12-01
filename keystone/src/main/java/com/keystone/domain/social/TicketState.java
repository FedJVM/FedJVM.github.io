// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.social;

import com.keystone.domain.identity.MatchId;

import java.time.Instant;
import java.util.Objects;

public sealed interface TicketState permits TicketState.Queued, TicketState.Matched, TicketState.Cancelled {
    record Queued(Instant enqueuedAt) implements TicketState {
        public Queued {
            Objects.requireNonNull(enqueuedAt, "enqueuedAt required");
        }
    }

    record Matched(MatchId matchId, Instant matchedAt) implements TicketState {
        public Matched {
            Objects.requireNonNull(matchId, "matchId required");
            Objects.requireNonNull(matchedAt, "matchedAt required");
        }
    }

    record Cancelled(Instant cancelledAt) implements TicketState {
        public Cancelled {
            Objects.requireNonNull(cancelledAt, "cancelledAt required");
        }
    }
}
