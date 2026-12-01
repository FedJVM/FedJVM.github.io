// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.capability.Actor;
import com.keystone.domain.capability.ActorKind;
import com.keystone.domain.economy.CrossSiteWallet;
import com.keystone.domain.economy.InventoryResource;
import com.keystone.domain.economy.ItemLedger;
import com.keystone.domain.economy.LedgerUnits;
import com.keystone.domain.economy.TradeOffer;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.mutation.PendingTransition;
import com.keystone.domain.mutation.ResourceKind;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.mutation.TransitionRecord;
import com.keystone.domain.asset.BlobContent;
import com.keystone.domain.asset.BlobCoordinate;
import com.keystone.storage.inmemory.InMemoryBlobStore;
import com.keystone.storage.inmemory.InMemoryEconomyLedger;
import com.keystone.storage.inmemory.InMemoryEventBus;
import com.keystone.storage.inmemory.InMemoryTransitionLog;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageContractTest {
    abstract static class EconomyLedgerContract {
        abstract EconomyLedger newLedger();

        @Test
        void rejectsStaleInventoryVersions() {
            EconomyLedger ledger = newLedger();
            InventoryResource opened = InventoryResource.open(PlayerId.of("p1"), ItemLedger.EMPTY, new LedgerUnits(10), PlayerOrigin.DIRECT_PORTAL);
            ledger.saveInventory(opened);
            InventoryResource credited = opened.credit(new TradeOffer(new LedgerUnits(5), ItemLedger.EMPTY));
            ledger.saveInventory(credited);
            assertThrows(OptimisticLockConflict.class, () -> ledger.saveInventory(credited));
            assertThrows(OptimisticLockConflict.class, () -> ledger.saveInventory(opened));
            assertEquals(15, ledger.findInventory(PlayerId.of("p1")).orElseThrow().currency().amount());
        }

        @Test
        void rollsBackEveryTableWhenATransactionFails() {
            EconomyLedger ledger = newLedger();
            InventoryResource opened = InventoryResource.open(PlayerId.of("p1"), ItemLedger.EMPTY, LedgerUnits.ZERO, PlayerOrigin.DIRECT_PORTAL);
            ledger.saveInventory(opened);
            assertThrows(IllegalStateException.class, () -> ledger.executeInTransaction(() -> {
                ledger.saveInventory(opened.credit(new TradeOffer(new LedgerUnits(99), ItemLedger.EMPTY)));
                ledger.saveWallet(CrossSiteWallet.open(TenantId.of("t1")).creditRoyalty(new LedgerUnits(5)));
                ledger.markMatchSettled(MatchId.of("m1"));
                throw new IllegalStateException("simulated failure");
            }));
            assertEquals(0, ledger.findInventory(PlayerId.of("p1")).orElseThrow().currency().amount());
            assertTrue(ledger.findWallet(TenantId.of("t1")).isEmpty());
            assertTrue(ledger.markMatchSettled(MatchId.of("m1")));
            assertFalse(ledger.markMatchSettled(MatchId.of("m1")));
        }
    }

    abstract static class TransitionLogContract {
        abstract TransitionLog newLog();

        @Test
        void versionsEachResourceIndependentlyAndInOrder() {
            TransitionLog log = newLog();
            ResourceRef first = new ResourceRef(ResourceKind.MATCH, "m1");
            ResourceRef second = new ResourceRef(ResourceKind.MATCH, "m2");
            Actor system = new Actor(ActorKind.SYSTEM, "test");
            assertEquals(1, log.append(new PendingTransition(first, "a", system, "x", "y", Instant.now())).version());
            assertEquals(2, log.append(new PendingTransition(first, "b", system, "y", "z", Instant.now())).version());
            assertEquals(1, log.append(new PendingTransition(second, "a", system, "x", "y", Instant.now())).version());
            assertEquals(List.of("a", "b"), log.findByResource(first, 10).stream().map(TransitionRecord::intent).toList());
        }
    }

    abstract static class EventBusContract {
        abstract EventBus newBus();

        @Test
        void deliversTypedPayloadsToEverySubscriberAndIsolatesFailures() {
            EventBus bus = newBus();
            EventTopic<String> topic = new EventTopic<>("test.topic", String.class);
            List<String> delivered = new ArrayList<>();
            bus.subscribe(topic, payload -> { throw new IllegalStateException("broken consumer"); });
            bus.subscribe(topic, delivered::add);
            bus.publish(topic, "hello");
            assertEquals(List.of("hello"), delivered);
        }
    }

    abstract static class BlobStoreContract {
        abstract BlobStore newStore();

        @Test
        void storesImmutableContent() {
            BlobStore store = newStore();
            byte[] source = "export const x = 1;".getBytes();
            BlobCoordinate coordinate = new BlobCoordinate("bucket", "x.js");
            store.put(coordinate, BlobContent.copyOf(source), "application/javascript");
            source[0] = 'X';
            assertEquals('e', store.get(coordinate).orElseThrow().content().toByteArray()[0]);
            assertTrue(store.get(new BlobCoordinate("bucket", "missing.js")).isEmpty());
        }
    }

    @Nested
    class InMemoryEconomyLedgerContract extends EconomyLedgerContract {
        @Override
        EconomyLedger newLedger() {
            return new InMemoryEconomyLedger();
        }
    }

    @Nested
    class InMemoryTransitionLogContract extends TransitionLogContract {
        @Override
        TransitionLog newLog() {
            return new InMemoryTransitionLog();
        }
    }

    @Nested
    class InMemoryEventBusContract extends EventBusContract {
        @Override
        EventBus newBus() {
            return new InMemoryEventBus();
        }
    }

    @Nested
    class InMemoryBlobStoreContract extends BlobStoreContract {
        @Override
        BlobStore newStore() {
            return new InMemoryBlobStore();
        }
    }
}
