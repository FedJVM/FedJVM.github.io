// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.federation;

import com.keystone.governor.asset.BundleUpdatedEvent;

import java.time.Instant;
import java.util.Locale;

public record BundleUpdateNotice(
    String gameId,
    String bundleId,
    String version,
    String kind,
    long lightweightBytes,
    String releaseSignature,
    Instant occurredAt
) {
    public static BundleUpdateNotice of(BundleUpdatedEvent event) {
        return new BundleUpdateNotice(
            event.gameId().value(),
            event.bundleId().value(),
            event.version().toString(),
            event.kind().name(),
            event.lightweightBytes(),
            event.releaseSignature().value(),
            event.occurredAt());
    }

    public String eventType() {
        return "bundle." + kind.toLowerCase(Locale.ROOT);
    }
}
