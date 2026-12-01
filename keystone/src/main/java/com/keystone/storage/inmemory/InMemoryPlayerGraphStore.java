// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage.inmemory;

import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.TicketId;
import com.keystone.domain.social.ExternalIdentity;
import com.keystone.domain.social.MatchmakingTicket;
import com.keystone.domain.social.PlayerAccount;
import com.keystone.domain.social.PlayerGraphResource;
import com.keystone.domain.social.Region;
import com.keystone.storage.PlayerGraphStore;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@InMemoryInfrastructure
public class InMemoryPlayerGraphStore implements PlayerGraphStore {
    private final Map<PlayerId, PlayerGraphResource> nodesByPlayer = new ConcurrentHashMap<>();
    private final Map<PlayerId, PlayerAccount> accountsByPlayer = new ConcurrentHashMap<>();
    private final Map<ExternalIdentity, PlayerId> playersByExternalIdentity = new ConcurrentHashMap<>();
    private final Map<TicketId, MatchmakingTicket> ticketsById = new ConcurrentHashMap<>();

    @Override
    public void saveNode(PlayerGraphResource node) {
        nodesByPlayer.put(node.playerId(), node);
    }

    @Override
    public Optional<PlayerGraphResource> findNode(PlayerId playerId) {
        return Optional.ofNullable(nodesByPlayer.get(playerId));
    }

    @Override
    public void saveAccount(PlayerAccount account) {
        accountsByPlayer.put(account.playerId(), account);
        account.externalIdentity().ifPresent(identity -> playersByExternalIdentity.put(identity, account.playerId()));
    }

    @Override
    public Optional<PlayerAccount> findAccount(PlayerId playerId) {
        return Optional.ofNullable(accountsByPlayer.get(playerId));
    }

    @Override
    public Optional<PlayerAccount> findAccountByExternalIdentity(ExternalIdentity identity) {
        return Optional.ofNullable(playersByExternalIdentity.get(identity)).map(accountsByPlayer::get);
    }

    @Override
    public void saveTicket(MatchmakingTicket ticket) {
        ticketsById.put(ticket.ticketId(), ticket);
    }

    @Override
    public Optional<MatchmakingTicket> findTicket(TicketId ticketId) {
        return Optional.ofNullable(ticketsById.get(ticketId));
    }

    @Override
    public List<MatchmakingTicket> findQueuedTickets(GameId gameId, Region region) {
        return ticketsById.values().stream()
            .filter(MatchmakingTicket::isQueued)
            .filter(ticket -> ticket.gameId().equals(gameId) && ticket.region().equals(region))
            .sorted(Comparator.comparing(MatchmakingTicket::enqueuedAt))
            .toList();
    }
}
