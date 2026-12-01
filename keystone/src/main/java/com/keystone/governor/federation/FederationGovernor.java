// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.federation;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.asset.AssetTier;
import com.keystone.domain.asset.SemVer;
import com.keystone.domain.capability.OperatorCapability;
import com.keystone.domain.capability.PartnerCapability;
import com.keystone.domain.capability.SystemCapability;
import com.keystone.domain.federation.PartnerOriginDomain;
import com.keystone.domain.federation.PartnerSiteResource;
import com.keystone.domain.federation.PartnerStanding;
import com.keystone.domain.federation.RuleModifiers;
import com.keystone.domain.federation.TenantCustomizationSpec;
import com.keystone.domain.federation.WebhookEndpoint;
import com.keystone.domain.federation.WebhookSigningKey;
import com.keystone.domain.identity.DisplayName;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.mutation.ResourceKind;
import com.keystone.domain.mutation.ResourceNotFound;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.social.ExternalIdentity;
import com.keystone.governor.EventTopics;
import com.keystone.governor.MutationGateway;
import com.keystone.governor.ResourceAccess;
import com.keystone.governor.asset.AssetBundleGovernor;
import com.keystone.governor.asset.BootManifestView;
import com.keystone.governor.asset.BundleEventKind;
import com.keystone.governor.asset.BundleUpdatedEvent;
import com.keystone.governor.asset.PartnerThemeView;
import com.keystone.governor.economy.EconomyLedgerGovernor;
import com.keystone.governor.social.PlayerSessionView;
import com.keystone.governor.social.PlayerSessions;
import com.keystone.governor.social.SocialGraphGovernor;
import com.keystone.security.RedactedSecret;
import com.keystone.security.SecretGenerator;
import com.keystone.security.SsrfInetAddressFilter;
import com.keystone.storage.EventBus;
import com.keystone.storage.PartnerDirectory;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.StructuredTaskScope;

@Service
public class FederationGovernor {
    private static final SystemCapability BUNDLE_SYNC = new SystemCapability("bundle-sync");

    private final PartnerDirectory directory;
    private final MutationGateway gateway;
    private final EventBus eventBus;
    private final SsrfInetAddressFilter ssrfFilter;
    private final WebhookDispatcher webhookDispatcher;
    private final PartnerUpdateChannel updateChannel;
    private final AssetBundleGovernor assetGovernor;
    private final SocialGraphGovernor socialGovernor;
    private final EconomyLedgerGovernor economyGovernor;
    private final PlayerSessions playerSessions;
    private final Duration embedSessionTtl;

    public FederationGovernor(
        PartnerDirectory directory,
        MutationGateway gateway,
        EventBus eventBus,
        SsrfInetAddressFilter ssrfFilter,
        WebhookDispatcher webhookDispatcher,
        PartnerUpdateChannel updateChannel,
        AssetBundleGovernor assetGovernor,
        SocialGraphGovernor socialGovernor,
        EconomyLedgerGovernor economyGovernor,
        PlayerSessions playerSessions,
        KeystoneProperties properties
    ) {
        this.directory = directory;
        this.gateway = gateway;
        this.eventBus = eventBus;
        this.ssrfFilter = ssrfFilter;
        this.webhookDispatcher = webhookDispatcher;
        this.updateChannel = updateChannel;
        this.assetGovernor = assetGovernor;
        this.socialGovernor = socialGovernor;
        this.economyGovernor = economyGovernor;
        this.playerSessions = playerSessions;
        this.embedSessionTtl = properties.federation().embedSessionTtl();
    }

    @PostConstruct
    void subscribeToBundleUpdates() {
        eventBus.subscribe(EventTopics.BUNDLE_UPDATES, this::propagateBundleUpdate);
    }

    public PartnerCredentialsView registerPartner(DisplayName partnerName, PartnerOriginDomain origin, Optional<WebhookEndpoint> webhook) {
        ssrfFilter.requireSafeSyntax(origin.origin());
        webhook.ifPresent(endpoint -> ssrfFilter.requireSafeSyntax(endpoint.uri()));
        TenantId tenantId = TenantId.generate();
        RedactedSecret apiKey = SecretGenerator.generate(SecretGenerator.PARTNER_KEY_PREFIX);
        RedactedSecret webhookKey = SecretGenerator.generate(SecretGenerator.WEBHOOK_KEY_PREFIX);
        PartnerSiteResource partner = gateway.create(partnerAccess(tenantId), "registerPartner", SystemCapability.PUBLIC_REGISTRATION,
            () -> PartnerSiteResource.apply(tenantId, partnerName, origin, apiKey.fingerprint(), webhook,
                new WebhookSigningKey(webhookKey.rawSecret()), gateway.now())).after();
        return new PartnerCredentialsView(tenantId.value(), apiKey.rawSecret(), webhookKey.rawSecret(), partner.describeState());
    }

    public PartnerCapability authenticatePartner(String rawApiKey) {
        return directory.findByApiKey(new RedactedSecret(rawApiKey).fingerprint())
            .filter(partner -> !(partner.standing() instanceof PartnerStanding.Offboarded))
            .map(partner -> new PartnerCapability(partner.tenantId()))
            .orElseThrow(() -> new ConstraintViolation(RuleId.CREDENTIAL_INVALID, "partner API key is not recognized"));
    }

    public PartnerCredentialsView rotateApiKey(PartnerCapability partner) {
        RedactedSecret newKey = SecretGenerator.generate(SecretGenerator.PARTNER_KEY_PREFIX);
        PartnerSiteResource rotated = gateway.mutate(partnerAccess(partner.tenantId()), "rotateApiKey", newKey, partner,
            (current, key, capability) -> current.rotateApiKey(key.fingerprint())).after();
        return new PartnerCredentialsView(rotated.tenantId().value(), newKey.rawSecret(), null, rotated.describeState());
    }

    public PartnerSettingsView applyCustomization(PartnerCapability partner, TenantCustomizationSpec spec) {
        spec.spriteOverrides().values().forEach(ssrfFilter::requireSafeSyntax);
        return PartnerSettingsView.of(gateway.mutate(partnerAccess(partner.tenantId()), "applyCustomization", spec, partner,
            (current, requestedSpec, capability) -> current.applyCustomization(requestedSpec, gateway.now())).after());
    }

    public PartnerSettingsView settingsOf(PartnerCapability partner) {
        return PartnerSettingsView.of(requirePartner(partner.tenantId()));
    }

    public List<WebhookDeliveryView> webhookDeliveriesOf(PartnerCapability partner) {
        return directory.findDeliveries(partner.tenantId()).stream().map(WebhookDeliveryView::of).toList();
    }

    public PartnerSettingsView activatePartner(OperatorCapability operator, TenantId tenantId) {
        return PartnerSettingsView.of(gateway.mutate(partnerAccess(tenantId), "activatePartner", tenantId, operator,
            (current, ignored, capability) -> current.activate(gateway.now())).after());
    }

    public PartnerSettingsView suspendPartner(OperatorCapability operator, TenantId tenantId, String reason) {
        return PartnerSettingsView.of(gateway.mutate(partnerAccess(tenantId), "suspendPartner", reason, operator,
            (current, suspensionReason, capability) -> current.suspend(suspensionReason, gateway.now())).after());
    }

    public PartnerSettingsView offboardPartner(OperatorCapability operator, TenantId tenantId) {
        return PartnerSettingsView.of(gateway.mutate(partnerAccess(tenantId), "offboardPartner", tenantId, operator,
            (current, ignored, capability) -> current.offboard(gateway.now())).after());
    }

    public List<PartnerSettingsView> listPartners(OperatorCapability operator) {
        return directory.findAll().stream().map(PartnerSettingsView::of).toList();
    }

    public void requireActivePartners(Set<TenantId> tenantIds) {
        for (TenantId tenantId : tenantIds) {
            boolean isActive = directory.find(tenantId).map(PartnerSiteResource::isActive).orElse(false);
            Constraints.require(isActive, RuleId.ROLLOUT_TARGETS, () -> "rollout target " + tenantId + " is not an active partner");
        }
    }

    public Map<String, String> partnerVersionsFor(GameId gameId) {
        Map<String, String> versionsByTenant = new TreeMap<>();
        for (PartnerSiteResource partner : directory.findAll()) {
            SemVer synced = partner.overlay().syncedBundleVersions().get(gameId);
            if (synced != null) {
                versionsByTenant.put(partner.tenantId().value(), synced.toString());
            }
        }
        return versionsByTenant;
    }

    public Optional<RuleModifiers> hostModifiers(TenantId tenantId) {
        return directory.find(tenantId)
            .filter(PartnerSiteResource::isActive)
            .map(partner -> partner.overlay().customizationSpec().ruleModifiers());
    }

    public BootManifestView themedBootManifest(GameId gameId, AssetTier tier, TenantId tenantId) {
        PartnerSiteResource partner = requirePartner(tenantId);
        partner.requireActive();
        TenantCustomizationSpec spec = partner.overlay().customizationSpec();
        Map<String, String> sprites = new TreeMap<>();
        spec.spriteOverrides().forEach((slot, uri) -> sprites.put(slot.name(), uri.toString()));
        PartnerThemeView theme = new PartnerThemeView(tenantId.value(), new TreeMap<>(spec.cssVariables()), sprites,
            spec.ruleModifiers().gravityMultiplier(), spec.ruleModifiers().matchDurationSeconds());
        return assetGovernor.bootManifest(gameId, tier, PlayerOrigin.viaPartner(tenantId)).withTheme(theme);
    }

    public EmbedSessionView issueEmbedSession(PartnerCapability partnerCapability, EmbedRequest request) {
        ResourceRef partnerRef = ResourceRef.of(ResourceKind.PARTNER, partnerCapability.tenantId());
        return gateway.reportingRejections(partnerRef, partnerCapability, () -> {
            PartnerSiteResource partner = requirePartner(partnerCapability.tenantId());
            partner.requireActive();
            PlayerOrigin origin = PlayerOrigin.viaPartner(partner.tenantId());
            PlayerId playerId = socialGovernor.linkExternalIdentity(
                new ExternalIdentity(partner.tenantId(), request.externalUserId()), request.region());
            runJoinHandshake(List.of(
                () -> economyGovernor.requireInventoryReady(playerId),
                () -> socialGovernor.requireInGoodStanding(playerId),
                () -> assetGovernor.requireJoinableVersion(request.gameId(), request.clientVersion(), origin)));
            PlayerSessionView session = playerSessions.issue(
                playerId, origin, Optional.of(partner.origin()), gateway.now().plus(embedSessionTtl));
            return new EmbedSessionView(session, request.clientVersion().toString(), request.gameId().value());
        });
    }

    private static void runJoinHandshake(List<Runnable> checks) {
        try (var scope = StructuredTaskScope.<Object>open()) {
            checks.forEach(scope::fork);
            scope.join();
        } catch (ExecutionException failedCheck) {
            if (failedCheck.getCause() instanceof RuntimeException runtimeFailure) {
                throw runtimeFailure;
            }
            throw new IllegalStateException("join handshake failed", failedCheck.getCause());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("join handshake interrupted", interrupted);
        }
    }

    private void propagateBundleUpdate(BundleUpdatedEvent event) {
        BundleUpdateNotice notice = BundleUpdateNotice.of(event);
        for (PartnerSiteResource partner : directory.findAll()) {
            if (!partner.isActive() || !event.rollout().includes(partner.tenantId())) {
                continue;
            }
            if (event.kind() == BundleEventKind.WENT_LIVE) {
                gateway.mutate(partnerAccess(partner.tenantId()), "recordSyncedVersion", event, BUNDLE_SYNC,
                    (current, update, capability) -> current.recordSyncedVersion(update.gameId(), update.version(), gateway.now()));
            }
            updateChannel.push(partner.tenantId(), notice);
            webhookDispatcher.dispatch(partner, notice.eventType(), notice);
        }
    }

    private PartnerSiteResource requirePartner(TenantId tenantId) {
        return directory.find(tenantId).orElseThrow(() -> new ResourceNotFound(ResourceRef.of(ResourceKind.PARTNER, tenantId)));
    }

    private ResourceAccess<PartnerSiteResource> partnerAccess(TenantId tenantId) {
        return new ResourceAccess<>(ResourceRef.of(ResourceKind.PARTNER, tenantId), () -> directory.find(tenantId), directory::save);
    }
}
