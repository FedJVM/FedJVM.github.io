// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage.inmemory;

import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.identity.MatchId;
import com.keystone.storage.MatchStateStore;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@InMemoryInfrastructure
public class InMemoryMatchStateStore implements MatchStateStore {
    private final Map<MatchId, MatchSessionResource> sessionsByMatch = new ConcurrentHashMap<>();

    @Override
    public void save(MatchSessionResource session) {
        sessionsByMatch.put(session.matchId(), session);
    }

    @Override
    public Optional<MatchSessionResource> find(MatchId matchId) {
        return Optional.ofNullable(sessionsByMatch.get(matchId));
    }

    @Override
    public List<MatchSessionResource> findAll() {
        return List.copyOf(sessionsByMatch.values());
    }
}
