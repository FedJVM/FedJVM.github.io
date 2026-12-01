// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.domain.arena.RawIntentFrame;
import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.TicketId;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.IntentOutcome;
import com.keystone.governor.arena.AuthoritativeArenaGovernor;
import com.keystone.governor.arena.PlayerMatchView;
import com.keystone.governor.arena.SpectatorMatchView;
import com.keystone.governor.social.MatchmakingGovernor;
import com.keystone.governor.social.TicketView;
import com.keystone.web.request.TicketRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class MatchController {
    private final MatchmakingGovernor matchmakingGovernor;
    private final AuthoritativeArenaGovernor arenaGovernor;

    public MatchController(MatchmakingGovernor matchmakingGovernor, AuthoritativeArenaGovernor arenaGovernor) {
        this.matchmakingGovernor = matchmakingGovernor;
        this.arenaGovernor = arenaGovernor;
    }

    @PostMapping("/matchmaking/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    public TicketView enqueue(PlayerCapability player, @RequestBody TicketRequest request) {
        return matchmakingGovernor.enqueue(player, request.liftGameId(), request.liftClientVersion());
    }

    @GetMapping("/matchmaking/tickets/{ticketId}")
    public TicketView ticket(PlayerCapability player, @PathVariable String ticketId) {
        return matchmakingGovernor.ticketOf(player, TicketId.of(ticketId));
    }

    @DeleteMapping("/matchmaking/tickets/{ticketId}")
    public TicketView cancelTicket(PlayerCapability player, @PathVariable String ticketId) {
        return matchmakingGovernor.cancel(player, TicketId.of(ticketId));
    }

    @GetMapping("/matches/{matchId}/view")
    public PlayerMatchView playerView(PlayerCapability player, @PathVariable String matchId) {
        return arenaGovernor.playerView(MatchId.of(matchId), player);
    }

    @GetMapping("/matches/{matchId}/spectate")
    public SpectatorMatchView spectate(PlayerCapability player, @PathVariable String matchId) {
        return arenaGovernor.spectatorView(MatchId.of(matchId));
    }

    @PostMapping("/matches/{matchId}/intents")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public IntentReceipt submitIntent(PlayerCapability player, @PathVariable String matchId, @RequestBody RawIntentFrame frame) {
        return switch (arenaGovernor.submitIntent(MatchId.of(matchId), player, frame)) {
            case IntentOutcome.Accepted<Integer> accepted -> new IntentReceipt(accepted.result());
            case IntentOutcome.Rejected<Integer> rejected ->
                throw new ConstraintViolation(rejected.rejection().rule(), rejected.rejection().detail());
        };
    }
}
