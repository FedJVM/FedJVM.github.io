// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.domain.asset.GameBundleResource;
import com.keystone.domain.asset.PartnerBundleSyncState;
import com.keystone.domain.asset.ReleaseSignature;
import com.keystone.domain.asset.Rollout;
import com.keystone.domain.identity.TenantId;

import java.time.Instant;
import java.util.List;

public record ReleaseView(
    String bundleId,
    String gameId,
    String version,
    String state,
    String rulesetId,
    int fullAssetCount,
    int liteAssetCount,
    long liteBytes,
    String releaseSignature,
    String rollout,
    List<String> rolloutTenantIds,
    Instant stagedAt
) {
    public static final String ALL_PARTNERS = "ALL_PARTNERS";
    public static final String SELECTED_PARTNERS = "SELECTED_PARTNERS";

    public static ReleaseView of(GameBundleResource release) {
        Rollout rollout = release.syncState() instanceof PartnerBundleSyncState.FederatedLive live ? live.rollout() : null;
        return new ReleaseView(
            release.bundleId().value(),
            release.gameId().value(),
            release.version().toString(),
            release.stageName(),
            release.rulesetId().value(),
            release.manifest().fullAssets().size(),
            release.manifest().liteAssets().size(),
            release.manifest().totalLiteBytes(),
            release.signature().map(ReleaseSignature::value).orElse(null),
            describeRollout(rollout),
            rolloutTenants(rollout),
            release.stagedAt());
    }

    private static String describeRollout(Rollout rollout) {
        return switch (rollout) {
            case null -> null;
            case Rollout.AllPartners all -> ALL_PARTNERS;
            case Rollout.SelectedPartners selected -> SELECTED_PARTNERS;
        };
    }

    private static List<String> rolloutTenants(Rollout rollout) {
        if (rollout instanceof Rollout.SelectedPartners selected) {
            return selected.tenantIds().stream().map(TenantId::value).sorted().toList();
        }
        return List.of();
    }
}
