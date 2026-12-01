// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.capability.CredentialFingerprint;
import com.keystone.domain.federation.PartnerSiteResource;
import com.keystone.domain.federation.WebhookDelivery;
import com.keystone.domain.identity.TenantId;

import java.util.List;
import java.util.Optional;

public interface PartnerDirectory {
    void save(PartnerSiteResource partner);

    Optional<PartnerSiteResource> find(TenantId tenantId);

    Optional<PartnerSiteResource> findByApiKey(CredentialFingerprint apiKeyFingerprint);

    List<PartnerSiteResource> findAll();

    void saveDelivery(WebhookDelivery delivery);

    List<WebhookDelivery> findDeliveries(TenantId tenantId);
}
