// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.capability;

import com.keystone.domain.federation.PartnerOriginDomain;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.SessionId;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record PlayerCapability(
    PlayerId playerId,
    SessionId sessionId,
    PlayerOrigin origin,
    Optional<PartnerOriginDomain> boundOrigin,
    Instant expiresAt
) implements Capability {
    public PlayerCapability {
        Objects.requireNonNull(playerId, "playerId required");
        Objects.requireNonNull(sessionId, "sessionId required");
        Objects.requireNonNull(origin, "origin required");
        Objects.requireNonNull(boundOrigin, "boundOrigin required");
        Objects.requireNonNull(expiresAt, "expiresAt required");
    }

    @Override
    public Actor actor() {
        return new Actor(ActorKind.PLAYER, playerId.value());
    }

    public void requireActsAs(PlayerId expectedPlayer) {
        if (!playerId.equals(expectedPlayer)) {
            throw new ConstraintViolation(RuleId.CAPABILITY_SCOPE,
                "session for " + playerId + " cannot act as " + expectedPlayer);
        }
    }
}
