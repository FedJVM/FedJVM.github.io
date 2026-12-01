// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.anticheat;

import com.keystone.domain.arena.ServerTick;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.SessionId;

import java.time.Instant;
import java.util.Objects;

public record InputTelemetryResource(
    SessionId sessionId,
    MatchId matchId,
    PlayerId playerId,
    ServerTick serverTick,
    float inputIntervalMs,
    float aimAngleDeltaDegrees,
    float speedRatio,
    Instant recordedAt
) {
    public InputTelemetryResource {
        Objects.requireNonNull(sessionId, "sessionId required");
        Objects.requireNonNull(matchId, "matchId required");
        Objects.requireNonNull(playerId, "playerId required");
        Objects.requireNonNull(serverTick, "serverTick required");
        Objects.requireNonNull(recordedAt, "recordedAt required");
    }
}
