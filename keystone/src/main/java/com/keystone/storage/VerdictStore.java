// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.anticheat.AntiCheatPolicy;
import com.keystone.domain.anticheat.VerdictCase;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.VerdictId;

import java.util.List;
import java.util.Optional;

public interface VerdictStore {
    void save(VerdictCase verdictCase);

    Optional<VerdictCase> find(VerdictId verdictId);

    Optional<VerdictCase> findOpenCase(PlayerId suspect, MatchId matchId);

    List<VerdictCase> findBySuspect(PlayerId suspect);

    List<VerdictCase> findQuarantined();

    void savePolicy(AntiCheatPolicy policy);

    Optional<AntiCheatPolicy> findPolicy();
}
