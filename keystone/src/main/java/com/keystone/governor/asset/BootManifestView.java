// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import java.util.List;

public record BootManifestView(
    String gameId,
    String bundleId,
    String version,
    String tier,
    String releaseSignature,
    List<AssetDescriptorView> assets,
    ClientRulesView clientRules,
    PartnerThemeView theme
) {
    public BootManifestView withTheme(PartnerThemeView partnerTheme) {
        return new BootManifestView(gameId, bundleId, version, tier, releaseSignature, assets, clientRules, partnerTheme);
    }
}
