// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.security;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.identity.AssetId;
import com.keystone.domain.identity.BundleId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Instant;

@Component
public class AssetLinkSigner {
    public static final String DOWNLOAD_PATH = "/api/v1/assets/{bundleId}/{assetId}";

    private final String signingSecret;
    private final KeystoneProperties.Assets assets;

    public AssetLinkSigner(KeystoneProperties properties) {
        this.signingSecret = properties.security().signingSecret();
        this.assets = properties.assets();
    }

    public URI signedDownloadUrl(BundleId bundleId, AssetId assetId, Instant now) {
        long expiresAtEpochSecond = now.plus(assets.downloadLinkTtl()).getEpochSecond();
        return UriComponentsBuilder.fromUri(assets.publicBaseUrl())
            .path(DOWNLOAD_PATH)
            .queryParam("expires", expiresAtEpochSecond)
            .queryParam("signature", sign(bundleId, assetId, expiresAtEpochSecond))
            .buildAndExpand(bundleId.value(), assetId.value())
            .toUri();
    }

    public void requireValid(BundleId bundleId, AssetId assetId, long expiresAtEpochSecond, String signature, Instant now) {
        Constraints.require(now.getEpochSecond() < expiresAtEpochSecond, RuleId.DOWNLOAD_LINK_INVALID,
            () -> "download link has expired");
        Constraints.require(CryptographicDigests.isSameSignature(sign(bundleId, assetId, expiresAtEpochSecond), signature),
            RuleId.DOWNLOAD_LINK_INVALID, () -> "download link signature does not match");
    }

    private String sign(BundleId bundleId, AssetId assetId, long expiresAtEpochSecond) {
        return CryptographicDigests.signHmacSha256(
            "asset:" + bundleId.value() + "/" + assetId.value() + ":" + expiresAtEpochSecond, signingSecret);
    }
}
