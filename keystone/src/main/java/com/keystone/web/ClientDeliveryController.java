// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.domain.asset.AssetTier;
import com.keystone.domain.identity.AssetId;
import com.keystone.domain.identity.BundleId;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.TenantId;
import com.keystone.governor.asset.AssetBundleGovernor;
import com.keystone.governor.asset.AssetDownload;
import com.keystone.governor.asset.BootManifestView;
import com.keystone.governor.federation.FederationGovernor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1")
public class ClientDeliveryController {
    private static final Duration IMMUTABLE_ASSET_MAX_AGE = Duration.ofDays(365);

    private final AssetBundleGovernor assetGovernor;
    private final FederationGovernor federationGovernor;

    public ClientDeliveryController(AssetBundleGovernor assetGovernor, FederationGovernor federationGovernor) {
        this.assetGovernor = assetGovernor;
        this.federationGovernor = federationGovernor;
    }

    @GetMapping("/games/{gameId}/manifest")
    public BootManifestView bootManifest(
        @PathVariable String gameId,
        @RequestParam(defaultValue = "FULL") String mode,
        @RequestParam(required = false) String tenant
    ) {
        AssetTier tier = AssetTier.fromClientMode(mode);
        if (tenant == null) {
            return assetGovernor.bootManifest(GameId.of(gameId), tier, PlayerOrigin.DIRECT_PORTAL);
        }
        return federationGovernor.themedBootManifest(GameId.of(gameId), tier, TenantId.of(tenant));
    }

    @GetMapping("/assets/{bundleId}/{assetId}")
    public ResponseEntity<byte[]> downloadAsset(
        @PathVariable String bundleId,
        @PathVariable String assetId,
        @RequestParam long expires,
        @RequestParam String signature
    ) {
        AssetDownload download = assetGovernor.downloadAsset(BundleId.of(bundleId), AssetId.of(assetId), expires, signature);
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType(download.contentType()))
            .cacheControl(CacheControl.maxAge(IMMUTABLE_ASSET_MAX_AGE).cachePublic().immutable())
            .eTag("\"" + download.sha256().hex() + "\"")
            .header("Repr-Digest", "sha-384=:" + download.subresourceIntegrity().base64Digest() + ":")
            .header("X-Subresource-Integrity", download.subresourceIntegrity().sha384())
            .header(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "*")
            .header("Cross-Origin-Resource-Policy", "cross-origin")
            .header("X-Content-Type-Options", "nosniff")
            .body(download.content().toByteArray());
    }
}
