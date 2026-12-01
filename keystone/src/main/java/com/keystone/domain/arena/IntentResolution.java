// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.rules.Rejection;

import java.util.Objects;
import java.util.Optional;

public record IntentResolution(PlayerId playerId, Optional<Rejection> rejection) {
    public IntentResolution {
        Objects.requireNonNull(playerId, "playerId required");
        Objects.requireNonNull(rejection, "rejection required");
    }

    public static IntentResolution accepted(PlayerId playerId) {
        return new IntentResolution(playerId, Optional.empty());
    }

    public static IntentResolution rejected(PlayerId playerId, Rejection rejection) {
        return new IntentResolution(playerId, Optional.of(rejection));
    }
}
