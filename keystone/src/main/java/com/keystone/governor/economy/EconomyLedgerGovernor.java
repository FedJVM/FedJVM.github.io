// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.economy;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.capability.Capability;
import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.capability.SystemCapability;
import com.keystone.domain.economy.CrossSiteWallet;
import com.keystone.domain.economy.InventoryResource;
import com.keystone.domain.economy.ItemLedger;
import com.keystone.domain.economy.LedgerUnits;
import com.keystone.domain.economy.RoyaltyEntry;
import com.keystone.domain.economy.TradeOffer;
import com.keystone.domain.economy.TradeResource;
import com.keystone.domain.identity.ItemId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.identity.TradeId;
import com.keystone.domain.mutation.ResourceKind;
import com.keystone.domain.mutation.ResourceNotFound;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;
import com.keystone.governor.EventTopics;
import com.keystone.governor.MutationGateway;
import com.keystone.governor.ResourceAccess;
import com.keystone.storage.EconomyLedger;
import com.keystone.storage.EventBus;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

@Service
public class EconomyLedgerGovernor {
    private static final SystemCapability SETTLEMENT = new SystemCapability("match-settlement");
    private static final String TROPHY_ITEM_PREFIX = "trophy-";

    private record PendingWrite(ResourceRef resource, String intent, Optional<Object> before, Object after) {}

    private final EconomyLedger ledger;
    private final EventBus eventBus;
    private final MutationGateway gateway;
    private final double partnerRoyaltyRate;
    private final KeystoneProperties.Economy economySettings;

    public EconomyLedgerGovernor(EconomyLedger ledger, EventBus eventBus, MutationGateway gateway, KeystoneProperties properties) {
        this.ledger = ledger;
        this.eventBus = eventBus;
        this.gateway = gateway;
        this.partnerRoyaltyRate = properties.federation().partnerRoyaltyRate();
        this.economySettings = properties.economy();
    }

    @PostConstruct
    void subscribeToSettlements() {
        eventBus.subscribe(EventTopics.MATCH_SETTLED, event -> settleMatchRewards(event.settledMatch()));
    }

    public InventoryView openInventory(PlayerId playerId, PlayerOrigin origin, SystemCapability capability) {
        ItemLedger starterItems = ItemLedger.of(ItemId.of(economySettings.starterItem()), 1L);
        LedgerUnits startingBalance = new LedgerUnits(economySettings.startingBalance());
        return InventoryView.of(gateway.create(inventoryAccess(playerId), "openInventory", capability,
            () -> InventoryResource.open(playerId, starterItems, startingBalance, origin)).after());
    }

    public void requireInventoryReady(PlayerId playerId) {
        requireInventory(playerId).requireUnlocked();
    }

    public InventoryView inventoryOf(PlayerCapability player) {
        return InventoryView.of(requireInventory(player.playerId()));
    }

    public SettlementReceipt settleMatchRewards(MatchSessionResource.Settled settledMatch) {
        ResourceRef matchRef = ResourceRef.of(ResourceKind.MATCH, settledMatch.matchId());
        List<PendingWrite> writes = new ArrayList<>();
        Map<String, Long> rewards = new TreeMap<>();
        Map<String, Long> royalties = new TreeMap<>();

        gateway.reportingRejections(matchRef, SETTLEMENT, () -> ledger.executeInTransaction(() -> {
            if (!ledger.markMatchSettled(settledMatch.matchId())) {
                throw new ConstraintViolation(RuleId.MATCH_SETTLED_ONCE, "match " + settledMatch.matchId() + " is already settled");
            }
            Map<TenantId, LedgerUnits> rewardBaseByTenant = new HashMap<>();
            Map<TenantId, Integer> playersByTenant = new HashMap<>();
            settledMatch.rewardsByPlayer().forEach((playerId, reward) -> {
                writes.add(creditPlayer(settledMatch, playerId, reward));
                rewards.put(playerId.value(), reward.amount());
                settledMatch.originOf(playerId).tenantId().ifPresent(tenantId -> {
                    rewardBaseByTenant.merge(tenantId, reward, LedgerUnits::add);
                    playersByTenant.merge(tenantId, 1, Integer::sum);
                });
            });
            rewardBaseByTenant.forEach((tenantId, rewardBase) -> {
                LedgerUnits royalty = rewardBase.multiplyByRate(partnerRoyaltyRate);
                writes.add(creditRoyalty(tenantId, royalty));
                ledger.appendRoyalty(new RoyaltyEntry(
                    tenantId, settledMatch.matchId(), playersByTenant.get(tenantId), rewardBase, royalty, gateway.now()));
                royalties.put(tenantId.value(), royalty.amount());
            });
            return writes.size();
        }));

        writes.forEach(write -> gateway.record(write.resource(), write.intent(), SETTLEMENT, write.before(), write.after()));
        return new SettlementReceipt(settledMatch.matchId().value(), rewards, royalties, gateway.now());
    }

    public TradeView openTrade(PlayerCapability player, TradeProposal proposal) {
        requireInventory(proposal.counterparty());
        TradeResource trade = TradeResource.open(player.playerId(), proposal.counterparty(), proposal.offered(), proposal.requested(), gateway.now());
        ResourceRef tradeRef = ResourceRef.of(ResourceKind.TRADE, trade.tradeId());
        List<PendingWrite> writes = gateway.reportingRejections(tradeRef, player, () -> ledger.executeInTransaction(() -> {
            InventoryResource initiator = requireInventory(player.playerId());
            InventoryResource locked = initiator.lockForTrade(trade.tradeId(), trade.offered());
            ledger.saveInventory(locked);
            ledger.saveTrade(trade);
            return List.of(
                inventoryWrite("lockEscrow", initiator, locked),
                new PendingWrite(tradeRef, "openTrade", Optional.empty(), trade));
        }));
        recordAll(writes, player);
        return TradeView.of(trade);
    }

    public TradeView acceptTrade(PlayerCapability player, TradeId tradeId) {
        ResourceRef tradeRef = ResourceRef.of(ResourceKind.TRADE, tradeId);
        List<PendingWrite> writes = new ArrayList<>();
        TradeResource completed = gateway.reportingRejections(tradeRef, player, () -> ledger.executeInTransaction(() -> {
            TradeResource trade = requireTrade(tradeId);
            player.requireActsAs(trade.counterparty());
            TradeResource settled = trade.complete(gateway.now());
            InventoryResource initiator = requireInventory(trade.initiator());
            InventoryResource counterparty = requireInventory(trade.counterparty());
            InventoryResource initiatorAfter = initiator.settleEscrowedTrade(tradeId, trade.offered(), trade.requested());
            InventoryResource counterpartyAfter = counterparty.exchange(trade.requested(), trade.offered());
            ledger.saveInventory(initiatorAfter);
            ledger.saveInventory(counterpartyAfter);
            ledger.saveTrade(settled);
            writes.add(inventoryWrite("completeTrade", initiator, initiatorAfter));
            writes.add(inventoryWrite("completeTrade", counterparty, counterpartyAfter));
            writes.add(new PendingWrite(tradeRef, "completeTrade", Optional.of(trade), settled));
            return settled;
        }));
        recordAll(writes, player);
        return TradeView.of(completed);
    }

    public TradeView cancelTrade(PlayerCapability player, TradeId tradeId) {
        ResourceRef tradeRef = ResourceRef.of(ResourceKind.TRADE, tradeId);
        List<PendingWrite> writes = new ArrayList<>();
        TradeResource cancelled = gateway.reportingRejections(tradeRef, player, () -> ledger.executeInTransaction(() -> {
            TradeResource trade = requireTrade(tradeId);
            if (!trade.involves(player.playerId())) {
                throw new ConstraintViolation(RuleId.CAPABILITY_SCOPE, player.playerId() + " is not a party to trade " + tradeId);
            }
            TradeResource cancelledTrade = trade.cancel(player.playerId(), gateway.now());
            InventoryResource initiator = requireInventory(trade.initiator());
            InventoryResource released = initiator.releaseEscrow(tradeId);
            ledger.saveInventory(released);
            ledger.saveTrade(cancelledTrade);
            writes.add(inventoryWrite("cancelTrade", initiator, released));
            writes.add(new PendingWrite(tradeRef, "cancelTrade", Optional.of(trade), cancelledTrade));
            return cancelledTrade;
        }));
        recordAll(writes, player);
        return TradeView.of(cancelled);
    }

    public List<TradeView> tradesOf(PlayerCapability player) {
        return ledger.findTradesInvolving(player.playerId()).stream().map(TradeView::of).toList();
    }

    public RoyaltyStatementView royaltyStatement(TenantId tenantId) {
        CrossSiteWallet wallet = ledger.findWallet(tenantId).orElseGet(() -> CrossSiteWallet.open(tenantId));
        List<RoyaltyStatementView.Entry> entries = ledger.findRoyalties(tenantId).stream()
            .map(entry -> new RoyaltyStatementView.Entry(entry.matchId().value(), entry.playersBrought(),
                entry.rewardBase().amount(), entry.royalty().amount(), entry.creditedAt()))
            .toList();
        return new RoyaltyStatementView(tenantId.value(), wallet.accumulatedRoyaltyUnits().amount(),
            wallet.settledMatchesCount(), partnerRoyaltyRate, entries);
    }

    private PendingWrite creditPlayer(MatchSessionResource.Settled settledMatch, PlayerId playerId, LedgerUnits reward) {
        InventoryResource current = ledger.findInventory(playerId)
            .orElseGet(() -> InventoryResource.open(playerId, ItemLedger.EMPTY, LedgerUnits.ZERO, settledMatch.originOf(playerId)));
        boolean isWinner = settledMatch.outcome().placements().stream()
            .anyMatch(placement -> placement.isWinner() && placement.playerId().equals(playerId));
        ItemLedger trophies = isWinner ? ItemLedger.of(ItemId.of(TROPHY_ITEM_PREFIX + settledMatch.gameId().value()), 1L) : ItemLedger.EMPTY;
        InventoryResource credited = current.credit(new TradeOffer(reward, trophies));
        ledger.saveInventory(credited);
        return inventoryWrite("settleMatchRewards", current, credited);
    }

    private PendingWrite creditRoyalty(TenantId tenantId, LedgerUnits royalty) {
        Optional<CrossSiteWallet> existing = ledger.findWallet(tenantId);
        CrossSiteWallet credited = existing.orElseGet(() -> CrossSiteWallet.open(tenantId)).creditRoyalty(royalty);
        ledger.saveWallet(credited);
        return new PendingWrite(ResourceRef.of(ResourceKind.WALLET, tenantId), "creditRoyalty", existing.map(Object.class::cast), credited);
    }

    private static PendingWrite inventoryWrite(String intent, InventoryResource before, InventoryResource after) {
        return new PendingWrite(ResourceRef.of(ResourceKind.INVENTORY, after.playerId()), intent, Optional.of(before), after);
    }

    private void recordAll(List<PendingWrite> writes, Capability capability) {
        writes.forEach(write -> gateway.record(write.resource(), write.intent(), capability, write.before(), write.after()));
    }

    private InventoryResource requireInventory(PlayerId playerId) {
        return ledger.findInventory(playerId)
            .orElseThrow(() -> new ResourceNotFound(ResourceRef.of(ResourceKind.INVENTORY, playerId)));
    }

    private TradeResource requireTrade(TradeId tradeId) {
        return ledger.findTrade(tradeId).orElseThrow(() -> new ResourceNotFound(ResourceRef.of(ResourceKind.TRADE, tradeId)));
    }

    private ResourceAccess<InventoryResource> inventoryAccess(PlayerId playerId) {
        return new ResourceAccess<>(ResourceRef.of(ResourceKind.INVENTORY, playerId),
            () -> ledger.findInventory(playerId), ledger::saveInventory);
    }
}
