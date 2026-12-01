// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.identity.MatchId;

import java.util.List;
import java.util.Optional;

public interface MatchStateStore {
    void save(MatchSessionResource session);

    Optional<MatchSessionResource> find(MatchId matchId);

    List<MatchSessionResource> findAll();
}
