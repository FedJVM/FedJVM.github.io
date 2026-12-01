// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.domain.asset.ReleaseSignature;
import com.keystone.domain.asset.Rollout;
import com.keystone.domain.asset.SemVer;
import com.keystone.domain.identity.BundleId;
import com.keystone.domain.identity.GameId;

import java.time.Instant;
import java.util.Objects;

public record BundleUpdatedEvent(
    GameId gameId,
    BundleId bundleId,
    SemVer version,
    BundleEventKind kind,
    long lightweightBytes,
    ReleaseSignature releaseSignature,
    Rollout rollout,
    Instant occurredAt
) {
    public BundleUpdatedEvent {
        Objects.requireNonNull(gameId, "gameId required");
        Objects.requireNonNull(bundleId, "bundleId required");
        Objects.requireNonNull(version, "version required");
        Objects.requireNonNull(kind, "kind required");
        Objects.requireNonNull(releaseSignature, "releaseSignature required");
        Objects.requireNonNull(rollout, "rollout required");
        Objects.requireNonNull(occurredAt, "occurredAt required");
    }
}
