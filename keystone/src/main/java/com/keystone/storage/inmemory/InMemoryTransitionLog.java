// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage.inmemory;

import com.keystone.domain.mutation.PendingTransition;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.mutation.TransitionRecord;
import com.keystone.storage.TransitionLog;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@InMemoryInfrastructure
public class InMemoryTransitionLog implements TransitionLog {
    private static final int RETAINED_RECORDS_PER_RESOURCE = 4_096;

    private final Map<ResourceRef, Deque<TransitionRecord>> recordsByResource = new HashMap<>();
    private final Map<ResourceRef, Long> latestVersionByResource = new HashMap<>();

    @Override
    public synchronized TransitionRecord append(PendingTransition transition) {
        long version = latestVersionByResource.merge(transition.resource(), 1L, Long::sum);
        TransitionRecord record = transition.withVersion(version);
        Deque<TransitionRecord> records = recordsByResource.computeIfAbsent(transition.resource(), resource -> new ArrayDeque<>());
        records.addLast(record);
        if (records.size() > RETAINED_RECORDS_PER_RESOURCE) {
            records.removeFirst();
        }
        return record;
    }

    @Override
    public synchronized List<TransitionRecord> findByResource(ResourceRef resource, int limit) {
        Deque<TransitionRecord> records = recordsByResource.getOrDefault(resource, new ArrayDeque<>());
        return records.stream().skip(Math.max(0, records.size() - limit)).toList();
    }

    @Override
    public synchronized List<TransitionRecord> findRecent(int limit) {
        return recordsByResource.values().stream()
            .flatMap(Deque::stream)
            .sorted(Comparator.comparing(TransitionRecord::at).reversed())
            .limit(limit)
            .toList();
    }
}
