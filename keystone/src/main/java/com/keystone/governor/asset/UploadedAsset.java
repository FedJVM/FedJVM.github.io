// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.domain.asset.AssetSlot;
import com.keystone.domain.asset.AssetTier;
import com.keystone.domain.asset.BlobContent;
import com.keystone.domain.identity.AssetId;

import java.util.Objects;
import java.util.Set;

public record UploadedAsset(AssetId assetId, AssetSlot slot, AssetTier tier, BlobContent content, Set<AssetId> dependencies) {
    public UploadedAsset {
        Objects.requireNonNull(assetId, "assetId required");
        Objects.requireNonNull(slot, "slot required");
        Objects.requireNonNull(tier, "tier required");
        Objects.requireNonNull(content, "content required");
        dependencies = Set.copyOf(dependencies);
    }
}
