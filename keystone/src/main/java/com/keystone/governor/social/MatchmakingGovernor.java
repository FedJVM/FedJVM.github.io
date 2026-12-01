// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.social;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.asset.SemVer;
import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.capability.SystemCapability;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.TicketId;
import com.keystone.domain.mutation.ResourceKind;
import com.keystone.domain.mutation.ResourceNotFound;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.ruleset.MatchFormat;
import com.keystone.domain.social.MatchmakingTicket;
import com.keystone.domain.social.PlayerGraphResource;
import com.keystone.domain.social.Region;
import com.keystone.governor.MutationGateway;
import com.keystone.governor.ResourceAccess;
import com.keystone.governor.arena.AuthoritativeArenaGovernor;
import com.keystone.governor.asset.AssetBundleGovernor;
import com.keystone.governor.economy.EconomyLedgerGovernor;
import com.keystone.storage.PlayerGraphStore;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class MatchmakingGovernor {
    private static final SystemCapability MATCHMAKER = new SystemCapability("matchmaker");

    private final PlayerGraphStore graphStore;
    private final MutationGateway gateway;
    private final SocialGraphGovernor socialGovernor;
    private final AssetBundleGovernor assetGovernor;
    private final EconomyLedgerGovernor economyGovernor;
    private final AuthoritativeArenaGovernor arenaGovernor;
    private final KeystoneProperties.Matchmaking settings;
    private final float maxCollusionWeight;

    public MatchmakingGovernor(
        PlayerGraphStore graphStore,
        MutationGateway gateway,
        SocialGraphGovernor socialGovernor,
        AssetBundleGovernor assetGovernor,
        EconomyLedgerGovernor economyGovernor,
        AuthoritativeArenaGovernor arenaGovernor,
        KeystoneProperties properties
    ) {
        this.graphStore = graphStore;
        this.gateway = gateway;
        this.socialGovernor = socialGovernor;
        this.assetGovernor = assetGovernor;
        this.economyGovernor = economyGovernor;
        this.arenaGovernor = arenaGovernor;
        this.settings = properties.matchmaking();
        this.maxCollusionWeight = properties.anticheat().maxCollusionWeight();
    }

    public TicketView enqueue(PlayerCapability player, GameId gameId, SemVer clientVersion) {
        TicketId ticketId = TicketId.generate();
        MatchmakingTicket ticket = gateway.reportingRejections(ticketRef(ticketId), player, () -> {
            PlayerGraphResource node = socialGovernor.requireInGoodStanding(player.playerId());
            assetGovernor.requireJoinableVersion(gameId, clientVersion, player.origin());
            economyGovernor.requireInventoryReady(player.playerId());
            requireNoQueuedTicket(player.playerId(), gameId, node.preferredRegion());
            MatchmakingTicket queued = MatchmakingTicket.enqueue(node, gameId, player.origin(), gateway.now());
            return gateway.create(ticketAccess(queued.ticketId()), "enqueueTicket", player, () -> queued).after();
        });
        formMatches(gameId, ticket.region());
        return TicketView.of(requireTicket(ticket.ticketId()));
    }

    public TicketView ticketOf(PlayerCapability player, TicketId ticketId) {
        MatchmakingTicket ticket = requireOwnedTicket(player, ticketId);
        if (ticket.isQueued()) {
            formMatches(ticket.gameId(), ticket.region());
        }
        return TicketView.of(requireTicket(ticketId));
    }

    public TicketView cancel(PlayerCapability player, TicketId ticketId) {
        requireOwnedTicket(player, ticketId);
        return TicketView.of(gateway.mutate(ticketAccess(ticketId), "cancelTicket", ticketId, player,
            (ticket, ignored, capability) -> ticket.cancel(gateway.now())).after());
    }

    private void formMatches(GameId gameId, Region region) {
        ResourceRef queueRef = new ResourceRef(ResourceKind.TICKET, "queue:" + gameId + "@" + region);
        gateway.withLock(queueRef, () -> {
            MatchFormat format = assetGovernor.matchRulesFor(gameId, Optional.empty()).limits().format();
            List<MatchmakingTicket> waiting = new ArrayList<>(graphStore.findQueuedTickets(gameId, region));
            Optional<List<MatchmakingTicket>> group = findCompatibleGroup(waiting, format, gateway.now());
            while (group.isPresent()) {
                launchMatch(gameId, group.get());
                waiting.removeAll(group.get());
                group = findCompatibleGroup(waiting, format, gateway.now());
            }
            return waiting.size();
        });
    }

    private Optional<List<MatchmakingTicket>> findCompatibleGroup(List<MatchmakingTicket> waiting, MatchFormat format, Instant now) {
        for (MatchmakingTicket anchor : waiting) {
            long mmrWindow = settings.baseMmrWindow() + (long) settings.mmrWindowGrowthPerSecond() * anchor.waitedUntil(now).toSeconds();
            List<MatchmakingTicket> group = new ArrayList<>(List.of(anchor));
            for (MatchmakingTicket candidate : waiting) {
                if (group.size() >= format.maxPlayers()) {
                    break;
                }
                boolean isWithinWindow = anchor.skillRating().distanceTo(candidate.skillRating()) <= mmrWindow;
                if (!group.contains(candidate) && isWithinWindow && isCompatibleWith(candidate, group)) {
                    group.add(candidate);
                }
            }
            if (group.size() >= format.minPlayers()) {
                return Optional.of(group);
            }
        }
        return Optional.empty();
    }

    private boolean isCompatibleWith(MatchmakingTicket candidate, List<MatchmakingTicket> group) {
        return group.stream().noneMatch(member -> member.playerId().equals(candidate.playerId())
            || socialGovernor.collusionWeightBetween(member.playerId(), candidate.playerId()) >= maxCollusionWeight);
    }

    private void launchMatch(GameId gameId, List<MatchmakingTicket> group) {
        Map<PlayerId, PlayerOrigin> roster = new HashMap<>();
        group.forEach(ticket -> roster.put(ticket.playerId(), ticket.origin()));
        MatchId matchId = arenaGovernor.createMatch(gameId, roster, MATCHMAKER);
        for (MatchmakingTicket ticket : group) {
            gateway.mutate(ticketAccess(ticket.ticketId()), "matchInto", matchId, MATCHMAKER,
                (current, match, capability) -> current.matchInto(match, gateway.now()));
        }
    }

    private void requireNoQueuedTicket(PlayerId playerId, GameId gameId, Region region) {
        boolean hasQueuedTicket = graphStore.findQueuedTickets(gameId, region).stream()
            .anyMatch(ticket -> ticket.playerId().equals(playerId));
        if (hasQueuedTicket) {
            throw new ConstraintViolation(RuleId.RESOURCE_UNIQUE, playerId + " is already queued for " + gameId);
        }
    }

    private MatchmakingTicket requireOwnedTicket(PlayerCapability player, TicketId ticketId) {
        MatchmakingTicket ticket = requireTicket(ticketId);
        player.requireActsAs(ticket.playerId());
        return ticket;
    }

    private MatchmakingTicket requireTicket(TicketId ticketId) {
        return graphStore.findTicket(ticketId).orElseThrow(() -> new ResourceNotFound(ticketRef(ticketId)));
    }

    private static ResourceRef ticketRef(TicketId ticketId) {
        return ResourceRef.of(ResourceKind.TICKET, ticketId);
    }

    private ResourceAccess<MatchmakingTicket> ticketAccess(TicketId ticketId) {
        return new ResourceAccess<>(ticketRef(ticketId), () -> graphStore.findTicket(ticketId), graphStore::saveTicket);
    }
}
