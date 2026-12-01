// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.asset.AssetSlot;
import com.keystone.domain.asset.AssetTier;
import com.keystone.domain.federation.ResourceQuotaByteLimit;
import com.keystone.domain.federation.RuleModifiers;
import com.keystone.domain.federation.TenantCustomizationSpec;

import java.net.URI;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import static com.keystone.domain.rules.Constraints.requirePresent;

public record CustomizationRequest(
    String tier,
    Map<String, String> spriteOverrides,
    Map<String, String> cssVariables,
    Float gravityMultiplier,
    Integer matchDurationSeconds,
    Long quotaBytes,
    Long estimatedOverlayBytes
) {
    public TenantCustomizationSpec lift() {
        Map<AssetSlot, URI> overrides = new EnumMap<>(AssetSlot.class);
        Optional.ofNullable(spriteOverrides).orElse(Map.of())
            .forEach((slot, uri) -> overrides.put(Lift.enumValue(AssetSlot.class, slot, "spriteOverrides key"), Lift.uri(uri, "override for " + slot)));
        return new TenantCustomizationSpec(
            tier == null ? AssetTier.LIGHTWEIGHT : AssetTier.fromClientMode(tier),
            overrides,
            Optional.ofNullable(cssVariables).orElse(Map.of()),
            new RuleModifiers(requirePresent(gravityMultiplier, "gravityMultiplier"), requirePresent(matchDurationSeconds, "matchDurationSeconds")),
            quotaBytes == null ? ResourceQuotaByteLimit.LIGHTWEIGHT_CEILING : new ResourceQuotaByteLimit(quotaBytes),
            requirePresent(estimatedOverlayBytes, "estimatedOverlayBytes"));
    }
}
