// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.social;

import com.keystone.domain.identity.DisplayName;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.mutation.DescribesState;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record PlayerAccount(
    PlayerId playerId,
    DisplayName displayName,
    Optional<PasswordHash> passwordHash,
    PlayerOrigin origin,
    Optional<ExternalIdentity> externalIdentity,
    Instant registeredAt
) implements DescribesState {
    public PlayerAccount {
        Objects.requireNonNull(playerId, "playerId required");
        Objects.requireNonNull(displayName, "displayName required");
        Objects.requireNonNull(passwordHash, "passwordHash required");
        Objects.requireNonNull(origin, "origin required");
        Objects.requireNonNull(externalIdentity, "externalIdentity required");
        Objects.requireNonNull(registeredAt, "registeredAt required");
    }

    public static PlayerAccount portal(PlayerId playerId, DisplayName displayName, PasswordHash passwordHash, Instant at) {
        return new PlayerAccount(playerId, displayName, Optional.of(passwordHash), PlayerOrigin.DIRECT_PORTAL, Optional.empty(), at);
    }

    public static PlayerAccount federated(PlayerId playerId, DisplayName displayName, ExternalIdentity identity, Instant at) {
        return new PlayerAccount(
            playerId, displayName, Optional.empty(), PlayerOrigin.viaPartner(identity.tenantId()), Optional.of(identity), at);
    }

    @Override
    public String describeState() {
        return origin instanceof PlayerOrigin.DirectPortal ? "PortalAccount" : "FederatedAccount";
    }
}
