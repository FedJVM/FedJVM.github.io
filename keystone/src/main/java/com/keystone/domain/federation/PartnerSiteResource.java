// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.federation;

import com.keystone.domain.asset.SemVer;
import com.keystone.domain.capability.CredentialFingerprint;
import com.keystone.domain.identity.DisplayName;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.mutation.DescribesState;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record PartnerSiteResource(
    TenantId tenantId,
    DisplayName partnerName,
    PartnerOriginDomain origin,
    CredentialFingerprint apiKeyFingerprint,
    Optional<WebhookEndpoint> webhook,
    WebhookSigningKey webhookSigningKey,
    PartnerStanding standing,
    ThemeOverlayDoc overlay,
    Instant registeredAt
) implements DescribesState {
    public PartnerSiteResource {
        Objects.requireNonNull(tenantId, "tenantId required");
        Objects.requireNonNull(partnerName, "partnerName required");
        Objects.requireNonNull(origin, "origin required");
        Objects.requireNonNull(apiKeyFingerprint, "apiKeyFingerprint required");
        Objects.requireNonNull(webhook, "webhook required");
        Objects.requireNonNull(webhookSigningKey, "webhookSigningKey required");
        Objects.requireNonNull(standing, "standing required");
        Objects.requireNonNull(overlay, "overlay required");
        Objects.requireNonNull(registeredAt, "registeredAt required");
    }

    public static PartnerSiteResource apply(
        TenantId tenantId,
        DisplayName partnerName,
        PartnerOriginDomain origin,
        CredentialFingerprint apiKeyFingerprint,
        Optional<WebhookEndpoint> webhook,
        WebhookSigningKey webhookSigningKey,
        Instant at
    ) {
        return new PartnerSiteResource(
            tenantId, partnerName, origin, apiKeyFingerprint, webhook, webhookSigningKey,
            new PartnerStanding.Pending(at), ThemeOverlayDoc.initial(at), at);
    }

    public boolean isActive() {
        return standing instanceof PartnerStanding.Active;
    }

    public void requireActive() {
        if (!isActive()) {
            throw new ConstraintViolation(RuleId.PARTNER_STATE, "partner " + tenantId + " is " + describeState());
        }
    }

    public PartnerSiteResource activate(Instant at) {
        return switch (standing) {
            case PartnerStanding.Pending pending -> withStanding(new PartnerStanding.Active(at));
            case PartnerStanding.Suspended suspended -> withStanding(new PartnerStanding.Active(at));
            default -> throw illegalTransition("activate");
        };
    }

    public PartnerSiteResource suspend(String reason, Instant at) {
        if (standing instanceof PartnerStanding.Active) {
            return withStanding(new PartnerStanding.Suspended(reason, at));
        }
        throw illegalTransition("suspend");
    }

    public PartnerSiteResource offboard(Instant at) {
        return switch (standing) {
            case PartnerStanding.Pending pending -> withStanding(new PartnerStanding.Offboarded(at));
            case PartnerStanding.Suspended suspended -> withStanding(new PartnerStanding.Offboarded(at));
            default -> throw illegalTransition("offboard");
        };
    }

    public PartnerSiteResource rotateApiKey(CredentialFingerprint newFingerprint) {
        if (standing instanceof PartnerStanding.Offboarded) {
            throw illegalTransition("rotate the API key of");
        }
        return new PartnerSiteResource(
            tenantId, partnerName, origin, newFingerprint, webhook, webhookSigningKey, standing, overlay, registeredAt);
    }

    public PartnerSiteResource applyCustomization(TenantCustomizationSpec spec, Instant at) {
        requireActive();
        return withOverlay(overlay.withCustomizationSpec(spec, at));
    }

    public PartnerSiteResource recordSyncedVersion(GameId gameId, SemVer version, Instant at) {
        return withOverlay(overlay.withSyncedVersion(gameId, version, at));
    }

    @Override
    public String describeState() {
        return standing.getClass().getSimpleName();
    }

    private PartnerSiteResource withStanding(PartnerStanding nextStanding) {
        return new PartnerSiteResource(
            tenantId, partnerName, origin, apiKeyFingerprint, webhook, webhookSigningKey, nextStanding, overlay, registeredAt);
    }

    private PartnerSiteResource withOverlay(ThemeOverlayDoc nextOverlay) {
        return new PartnerSiteResource(
            tenantId, partnerName, origin, apiKeyFingerprint, webhook, webhookSigningKey, standing, nextOverlay, registeredAt);
    }

    private ConstraintViolation illegalTransition(String transitionName) {
        return new ConstraintViolation(RuleId.PARTNER_STATE,
            "cannot " + transitionName + " partner " + tenantId + " while " + describeState());
    }
}
