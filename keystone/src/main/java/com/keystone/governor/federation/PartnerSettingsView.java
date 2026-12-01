// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.federation;

import com.keystone.domain.federation.PartnerSiteResource;
import com.keystone.domain.federation.TenantCustomizationSpec;
import com.keystone.domain.federation.WebhookEndpoint;

import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;

public record PartnerSettingsView(
    String tenantId,
    String partnerName,
    String origin,
    String webhookUri,
    String standing,
    CustomizationView customization,
    Map<String, String> syncedBundleVersions,
    Instant registeredAt
) {
    public record CustomizationView(
        String tier,
        Map<String, String> cssVariables,
        Map<String, String> spriteOverrides,
        float gravityMultiplier,
        int matchDurationSeconds,
        long quotaBytes,
        long estimatedOverlayBytes
    ) {
        static CustomizationView of(TenantCustomizationSpec spec) {
            Map<String, String> sprites = new TreeMap<>();
            spec.spriteOverrides().forEach((slot, uri) -> sprites.put(slot.name(), uri.toString()));
            return new CustomizationView(
                spec.tier().name(),
                new TreeMap<>(spec.cssVariables()),
                sprites,
                spec.ruleModifiers().gravityMultiplier(),
                spec.ruleModifiers().matchDurationSeconds(),
                spec.quota().maxBytes(),
                spec.estimatedOverlayBytes());
        }
    }

    public static PartnerSettingsView of(PartnerSiteResource partner) {
        Map<String, String> synced = new TreeMap<>();
        partner.overlay().syncedBundleVersions().forEach((gameId, version) -> synced.put(gameId.value(), version.toString()));
        return new PartnerSettingsView(
            partner.tenantId().value(),
            partner.partnerName().value(),
            partner.origin().toString(),
            partner.webhook().map(WebhookEndpoint::uri).map(Object::toString).orElse(null),
            partner.describeState(),
            CustomizationView.of(partner.overlay().customizationSpec()),
            synced,
            partner.registeredAt());
    }
}
