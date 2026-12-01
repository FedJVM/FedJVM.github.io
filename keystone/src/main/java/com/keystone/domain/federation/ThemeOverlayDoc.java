// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.federation;

import com.keystone.domain.asset.SemVer;
import com.keystone.domain.identity.GameId;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public record ThemeOverlayDoc(
    TenantCustomizationSpec customizationSpec,
    Map<GameId, SemVer> syncedBundleVersions,
    Instant updatedAt
) {
    public ThemeOverlayDoc {
        Objects.requireNonNull(customizationSpec, "customizationSpec required");
        Objects.requireNonNull(updatedAt, "updatedAt required");
        syncedBundleVersions = Map.copyOf(syncedBundleVersions);
    }

    public static ThemeOverlayDoc initial(Instant at) {
        return new ThemeOverlayDoc(TenantCustomizationSpec.defaults(), Map.of(), at);
    }

    public ThemeOverlayDoc withCustomizationSpec(TenantCustomizationSpec newSpec, Instant at) {
        return new ThemeOverlayDoc(newSpec, syncedBundleVersions, at);
    }

    public ThemeOverlayDoc withSyncedVersion(GameId gameId, SemVer version, Instant at) {
        Map<GameId, SemVer> versions = new HashMap<>(syncedBundleVersions);
        versions.merge(gameId, version, (current, offered) -> offered.isNewerThan(current) ? offered : current);
        return new ThemeOverlayDoc(customizationSpec, versions, at);
    }
}
