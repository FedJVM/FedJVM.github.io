// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import com.keystone.domain.identity.AssetId;
import com.keystone.domain.identity.BundleId;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public record GameBundleManifest(
    BundleId bundleId,
    GameId gameId,
    SemVer version,
    Set<ClientScriptAsset> fullAssets,
    Set<ClientScriptAsset> liteAssets
) {
    public static final long LIGHTWEIGHT_CEILING_BYTES = 2L * 1024L * 1024L;

    public GameBundleManifest {
        Objects.requireNonNull(bundleId, "bundleId required");
        Objects.requireNonNull(gameId, "gameId required");
        Objects.requireNonNull(version, "version required");
        fullAssets = Set.copyOf(fullAssets);
        liteAssets = Set.copyOf(liteAssets);
        Constraints.require(!fullAssets.isEmpty() && !liteAssets.isEmpty(), RuleId.LITE_SUBSET,
            () -> "a release needs at least one full asset and one lightweight asset");
        requireDistinctAssetIds(fullAssets);
        requireLiteSubsetOfFull(fullAssets, liteAssets);
        requireLiteTierOnly(liteAssets);
        requireDependencyComplete(fullAssets, "full");
        requireDependencyComplete(liteAssets, "lightweight");
        requireWithinBudget(sumSizeBytes(liteAssets), LIGHTWEIGHT_CEILING_BYTES);
    }

    public static GameBundleManifest partition(BundleId bundleId, GameId gameId, SemVer version, Set<ClientScriptAsset> assets) {
        Set<ClientScriptAsset> liteAssets = assets.stream()
            .filter(asset -> asset.tier() == AssetTier.LIGHTWEIGHT)
            .collect(Collectors.toSet());
        return new GameBundleManifest(bundleId, gameId, version, assets, liteAssets);
    }

    public Set<ClientScriptAsset> assetsFor(AssetTier tier) {
        return tier == AssetTier.LIGHTWEIGHT ? liteAssets : fullAssets;
    }

    public Optional<ClientScriptAsset> findAsset(AssetId assetId) {
        return fullAssets.stream().filter(asset -> asset.assetId().equals(assetId)).findFirst();
    }

    public long totalLiteBytes() {
        return sumSizeBytes(liteAssets);
    }

    public void requireLiteWithin(long budgetBytes) {
        requireWithinBudget(totalLiteBytes(), budgetBytes);
    }

    private static void requireDistinctAssetIds(Set<ClientScriptAsset> assets) {
        Constraints.require(collectAssetIds(assets).size() == assets.size(), RuleId.RESOURCE_UNIQUE,
            () -> "asset ids within a release must be distinct");
    }

    private static void requireLiteSubsetOfFull(Set<ClientScriptAsset> fullAssets, Set<ClientScriptAsset> liteAssets) {
        Constraints.require(fullAssets.containsAll(liteAssets), RuleId.LITE_SUBSET,
            () -> "lightweight assets must be a subset of full assets");
    }

    private static void requireLiteTierOnly(Set<ClientScriptAsset> liteAssets) {
        for (ClientScriptAsset asset : liteAssets) {
            Constraints.require(asset.tier() == AssetTier.LIGHTWEIGHT, RuleId.LITE_SUBSET,
                () -> "asset " + asset.assetId() + " in the lightweight set must be LIGHTWEIGHT tier");
        }
    }

    private static void requireDependencyComplete(Set<ClientScriptAsset> assets, String setName) {
        Set<AssetId> presentIds = collectAssetIds(assets);
        for (ClientScriptAsset asset : assets) {
            Constraints.require(presentIds.containsAll(asset.dependencies()), RuleId.DEPENDENCY_COMPLETE,
                () -> "%s set is missing dependencies of %s: %s".formatted(setName, asset.assetId(), asset.dependencies()));
        }
    }

    private static void requireWithinBudget(long totalLiteBytes, long budgetBytes) {
        Constraints.require(totalLiteBytes <= budgetBytes, RuleId.LITE_BUDGET,
            () -> "lightweight assets total %d bytes, budget is %d bytes".formatted(totalLiteBytes, budgetBytes));
    }

    private static Set<AssetId> collectAssetIds(Set<ClientScriptAsset> assets) {
        return assets.stream().map(ClientScriptAsset::assetId).collect(Collectors.toSet());
    }

    private static long sumSizeBytes(Set<ClientScriptAsset> assets) {
        return assets.stream().mapToLong(ClientScriptAsset::sizeBytes).reduce(0L, Math::addExact);
    }
}
