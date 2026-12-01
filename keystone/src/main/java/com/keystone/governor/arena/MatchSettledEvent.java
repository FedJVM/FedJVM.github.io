// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.arena.MatchSessionResource;

import java.util.Objects;

public record MatchSettledEvent(MatchSessionResource.Settled settledMatch) {
    public MatchSettledEvent {
        Objects.requireNonNull(settledMatch, "settledMatch required");
    }
}
