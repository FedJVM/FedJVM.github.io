// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.game;

import com.keystone.domain.capability.DeveloperCapability;
import com.keystone.domain.identity.DeveloperId;
import com.keystone.domain.identity.DisplayName;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.mutation.DescribesState;

import java.time.Instant;
import java.util.Objects;

public record GameResource(GameId gameId, DisplayName title, DeveloperId owner, Instant registeredAt) implements DescribesState {
    public GameResource {
        Objects.requireNonNull(gameId, "gameId required");
        Objects.requireNonNull(title, "title required");
        Objects.requireNonNull(owner, "owner required");
        Objects.requireNonNull(registeredAt, "registeredAt required");
    }

    public void requireOwnedBy(DeveloperCapability developer) {
        developer.requireOwner(owner);
    }

    @Override
    public String describeState() {
        return "Registered";
    }
}
