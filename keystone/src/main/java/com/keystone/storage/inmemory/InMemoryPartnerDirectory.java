// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage.inmemory;

import com.keystone.domain.capability.CredentialFingerprint;
import com.keystone.domain.federation.PartnerSiteResource;
import com.keystone.domain.federation.WebhookDelivery;
import com.keystone.domain.identity.DeliveryId;
import com.keystone.domain.identity.TenantId;
import com.keystone.storage.PartnerDirectory;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@InMemoryInfrastructure
public class InMemoryPartnerDirectory implements PartnerDirectory {
    private final Map<TenantId, PartnerSiteResource> partnersByTenant = new ConcurrentHashMap<>();
    private final Map<DeliveryId, WebhookDelivery> deliveriesById = new ConcurrentHashMap<>();

    @Override
    public void save(PartnerSiteResource partner) {
        partnersByTenant.put(partner.tenantId(), partner);
    }

    @Override
    public Optional<PartnerSiteResource> find(TenantId tenantId) {
        return Optional.ofNullable(partnersByTenant.get(tenantId));
    }

    @Override
    public Optional<PartnerSiteResource> findByApiKey(CredentialFingerprint apiKeyFingerprint) {
        return partnersByTenant.values().stream()
            .filter(partner -> partner.apiKeyFingerprint().matches(apiKeyFingerprint))
            .findFirst();
    }

    @Override
    public List<PartnerSiteResource> findAll() {
        return List.copyOf(partnersByTenant.values());
    }

    @Override
    public void saveDelivery(WebhookDelivery delivery) {
        deliveriesById.put(delivery.deliveryId(), delivery);
    }

    @Override
    public List<WebhookDelivery> findDeliveries(TenantId tenantId) {
        return deliveriesById.values().stream()
            .filter(delivery -> delivery.tenantId().equals(tenantId))
            .sorted(Comparator.comparing(WebhookDelivery::createdAt))
            .toList();
    }
}
