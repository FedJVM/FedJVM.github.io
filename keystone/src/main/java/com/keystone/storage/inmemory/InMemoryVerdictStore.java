// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage.inmemory;

import com.keystone.domain.anticheat.AntiCheatPolicy;
import com.keystone.domain.anticheat.VerdictCase;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.VerdictId;
import com.keystone.storage.VerdictStore;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

@InMemoryInfrastructure
public class InMemoryVerdictStore implements VerdictStore {
    private final Map<VerdictId, VerdictCase> casesById = new ConcurrentHashMap<>();
    private final AtomicReference<AntiCheatPolicy> currentPolicy = new AtomicReference<>();

    @Override
    public void save(VerdictCase verdictCase) {
        casesById.put(verdictCase.verdictId(), verdictCase);
    }

    @Override
    public Optional<VerdictCase> find(VerdictId verdictId) {
        return Optional.ofNullable(casesById.get(verdictId));
    }

    @Override
    public Optional<VerdictCase> findOpenCase(PlayerId suspect, MatchId matchId) {
        return casesById.values().stream()
            .filter(verdictCase -> verdictCase.suspect().equals(suspect) && verdictCase.matchId().equals(matchId))
            .filter(verdictCase -> verdictCase.stage().isOpen())
            .findFirst();
    }

    @Override
    public List<VerdictCase> findBySuspect(PlayerId suspect) {
        return casesById.values().stream()
            .filter(verdictCase -> verdictCase.suspect().equals(suspect))
            .sorted(Comparator.comparing(VerdictCase::openedAt))
            .toList();
    }

    @Override
    public List<VerdictCase> findQuarantined() {
        return casesById.values().stream()
            .filter(VerdictCase::isQuarantined)
            .sorted(Comparator.comparing(VerdictCase::openedAt))
            .toList();
    }

    @Override
    public void savePolicy(AntiCheatPolicy policy) {
        currentPolicy.set(policy);
    }

    @Override
    public Optional<AntiCheatPolicy> findPolicy() {
        return Optional.ofNullable(currentPolicy.get());
    }
}
