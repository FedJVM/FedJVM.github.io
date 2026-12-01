// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.social;

import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.TicketId;
import com.keystone.domain.mutation.DescribesState;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public record MatchmakingTicket(
    TicketId ticketId,
    PlayerId playerId,
    GameId gameId,
    Region region,
    SkillRating skillRating,
    PlayerOrigin origin,
    TicketState state,
    Instant enqueuedAt
) implements DescribesState {
    public MatchmakingTicket {
        Objects.requireNonNull(ticketId, "ticketId required");
        Objects.requireNonNull(playerId, "playerId required");
        Objects.requireNonNull(gameId, "gameId required");
        Objects.requireNonNull(region, "region required");
        Objects.requireNonNull(skillRating, "skillRating required");
        Objects.requireNonNull(origin, "origin required");
        Objects.requireNonNull(state, "state required");
        Objects.requireNonNull(enqueuedAt, "enqueuedAt required");
    }

    public static MatchmakingTicket enqueue(PlayerGraphResource player, GameId gameId, PlayerOrigin origin, Instant at) {
        return new MatchmakingTicket(TicketId.generate(), player.playerId(), gameId, player.preferredRegion(),
            player.skillRating(), origin, new TicketState.Queued(at), at);
    }

    public boolean isQueued() {
        return state instanceof TicketState.Queued;
    }

    public Duration waitedUntil(Instant now) {
        return Duration.between(enqueuedAt, now);
    }

    public MatchmakingTicket matchInto(MatchId matchId, Instant at) {
        requireQueued("match");
        return withState(new TicketState.Matched(matchId, at));
    }

    public MatchmakingTicket cancel(Instant at) {
        requireQueued("cancel");
        return withState(new TicketState.Cancelled(at));
    }

    @Override
    public String describeState() {
        return state.getClass().getSimpleName();
    }

    private void requireQueued(String transitionName) {
        if (!isQueued()) {
            throw new ConstraintViolation(RuleId.TICKET_STATE,
                "cannot " + transitionName + " ticket " + ticketId + " while " + describeState());
        }
    }

    private MatchmakingTicket withState(TicketState nextState) {
        return new MatchmakingTicket(ticketId, playerId, gameId, region, skillRating, origin, nextState, enqueuedAt);
    }
}
