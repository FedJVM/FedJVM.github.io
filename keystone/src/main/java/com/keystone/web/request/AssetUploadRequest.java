// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.asset.AssetSlot;
import com.keystone.domain.asset.AssetTier;
import com.keystone.domain.asset.BlobContent;
import com.keystone.domain.identity.AssetId;
import com.keystone.governor.asset.UploadedAsset;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public record AssetUploadRequest(String assetId, String slot, String tier, String contentBase64, List<String> dependencies) {
    UploadedAsset lift() {
        return new UploadedAsset(
            AssetId.of(assetId),
            Lift.enumValue(AssetSlot.class, slot, "slot"),
            AssetTier.fromClientMode(tier),
            BlobContent.copyOf(Lift.base64(contentBase64, "contentBase64")),
            Optional.ofNullable(dependencies).orElse(List.of()).stream().map(AssetId::of).collect(Collectors.toSet()));
    }
}
