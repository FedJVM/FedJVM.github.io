// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.domain.capability.PartnerCapability;
import com.keystone.domain.identity.TenantId;
import com.keystone.governor.economy.EconomyLedgerGovernor;
import com.keystone.governor.economy.RoyaltyStatementView;
import com.keystone.governor.federation.EmbedSessionView;
import com.keystone.governor.federation.FederationGovernor;
import com.keystone.governor.federation.PartnerCredentialsView;
import com.keystone.governor.federation.PartnerSettingsView;
import com.keystone.governor.federation.WebhookDeliveryView;
import com.keystone.web.federation.PartnerUpdateStreams;
import com.keystone.web.request.CustomizationRequest;
import com.keystone.web.request.EmbedSessionRequest;
import com.keystone.web.request.PartnerRegistrationRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class PartnerController {
    private final FederationGovernor federationGovernor;
    private final EconomyLedgerGovernor economyGovernor;
    private final PartnerUpdateStreams updateStreams;

    public PartnerController(FederationGovernor federationGovernor, EconomyLedgerGovernor economyGovernor, PartnerUpdateStreams updateStreams) {
        this.federationGovernor = federationGovernor;
        this.economyGovernor = economyGovernor;
        this.updateStreams = updateStreams;
    }

    @PostMapping("/partners")
    @ResponseStatus(HttpStatus.CREATED)
    public PartnerCredentialsView register(@RequestBody PartnerRegistrationRequest request) {
        return federationGovernor.registerPartner(request.liftPartnerName(), request.liftOrigin(), request.liftWebhook());
    }

    @GetMapping("/partners/{tenantId}")
    public PartnerSettingsView settings(PartnerCapability partner, @PathVariable String tenantId) {
        partner.requireTenant(TenantId.of(tenantId));
        return federationGovernor.settingsOf(partner);
    }

    @PostMapping("/partners/{tenantId}/api-keys/rotate")
    public PartnerCredentialsView rotateApiKey(PartnerCapability partner, @PathVariable String tenantId) {
        partner.requireTenant(TenantId.of(tenantId));
        return federationGovernor.rotateApiKey(partner);
    }

    @PutMapping("/partners/{tenantId}/customization")
    public PartnerSettingsView customize(PartnerCapability partner, @PathVariable String tenantId, @RequestBody CustomizationRequest request) {
        partner.requireTenant(TenantId.of(tenantId));
        return federationGovernor.applyCustomization(partner, request.lift());
    }

    @GetMapping("/partners/{tenantId}/stream-updates")
    public SseEmitter streamUpdates(PartnerCapability partner, @PathVariable String tenantId) {
        partner.requireTenant(TenantId.of(tenantId));
        return updateStreams.open(partner.tenantId());
    }

    @GetMapping("/partners/{tenantId}/royalties")
    public RoyaltyStatementView royalties(PartnerCapability partner, @PathVariable String tenantId) {
        partner.requireTenant(TenantId.of(tenantId));
        return economyGovernor.royaltyStatement(partner.tenantId());
    }

    @GetMapping("/partners/{tenantId}/webhook-deliveries")
    public List<WebhookDeliveryView> webhookDeliveries(PartnerCapability partner, @PathVariable String tenantId) {
        partner.requireTenant(TenantId.of(tenantId));
        return federationGovernor.webhookDeliveriesOf(partner);
    }

    @PostMapping("/federation/embed-sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public EmbedSessionView issueEmbedSession(PartnerCapability partner, @RequestBody EmbedSessionRequest request) {
        return federationGovernor.issueEmbedSession(partner, request.lift());
    }
}
