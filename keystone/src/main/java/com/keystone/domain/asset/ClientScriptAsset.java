// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import com.keystone.domain.identity.AssetId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Objects;
import java.util.Set;

public record ClientScriptAsset(
    AssetId assetId,
    AssetSlot slot,
    AssetTier tier,
    BlobCoordinate location,
    long sizeBytes,
    Sha256Digest sha256,
    SubresourceIntegrityHash subresourceIntegrity,
    Set<AssetId> dependencies
) {
    public ClientScriptAsset {
        Objects.requireNonNull(assetId, "assetId required");
        Objects.requireNonNull(slot, "slot required");
        Objects.requireNonNull(tier, "tier required");
        Objects.requireNonNull(location, "location required");
        Objects.requireNonNull(sha256, "sha256 required");
        Objects.requireNonNull(subresourceIntegrity, "subresourceIntegrity required");
        Constraints.require(sizeBytes > 0L, RuleId.ASSET_SIZE_POSITIVE, () -> "asset " + assetId + " is empty");
        dependencies = Set.copyOf(dependencies);
    }
}
