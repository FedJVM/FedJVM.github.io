// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.TicketId;
import com.keystone.domain.social.ExternalIdentity;
import com.keystone.domain.social.MatchmakingTicket;
import com.keystone.domain.social.PlayerAccount;
import com.keystone.domain.social.PlayerGraphResource;
import com.keystone.domain.social.Region;

import java.util.List;
import java.util.Optional;

public interface PlayerGraphStore {
    void saveNode(PlayerGraphResource node);

    Optional<PlayerGraphResource> findNode(PlayerId playerId);

    void saveAccount(PlayerAccount account);

    Optional<PlayerAccount> findAccount(PlayerId playerId);

    Optional<PlayerAccount> findAccountByExternalIdentity(ExternalIdentity identity);

    void saveTicket(MatchmakingTicket ticket);

    Optional<MatchmakingTicket> findTicket(TicketId ticketId);

    List<MatchmakingTicket> findQueuedTickets(GameId gameId, Region region);
}
