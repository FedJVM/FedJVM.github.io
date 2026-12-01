// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.SessionId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record ValidatedPlayerIntent(
    PlayerId playerId,
    SessionId sessionId,
    ServerTick clientViewTick,
    MovementDelta movement,
    Aim aim,
    Optional<ShotIntent> shot,
    Instant receivedAt
) {
    public ValidatedPlayerIntent {
        Objects.requireNonNull(playerId, "playerId required");
        Objects.requireNonNull(sessionId, "sessionId required");
        Objects.requireNonNull(clientViewTick, "clientViewTick required");
        Objects.requireNonNull(movement, "movement required");
        Objects.requireNonNull(aim, "aim required");
        Objects.requireNonNull(shot, "shot required");
        Objects.requireNonNull(receivedAt, "receivedAt required");
    }

    public boolean firesWeapon() {
        return shot.isPresent();
    }
}
