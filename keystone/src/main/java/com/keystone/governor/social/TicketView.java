// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.social;

import com.keystone.domain.social.MatchmakingTicket;
import com.keystone.domain.social.TicketState;

import java.time.Instant;

public record TicketView(String ticketId, String gameId, String region, String state, String matchId, Instant enqueuedAt) {
    public static TicketView of(MatchmakingTicket ticket) {
        String matchId = ticket.state() instanceof TicketState.Matched matched ? matched.matchId().value() : null;
        return new TicketView(ticket.ticketId().value(), ticket.gameId().value(), ticket.region().code(),
            ticket.describeState(), matchId, ticket.enqueuedAt());
    }
}
