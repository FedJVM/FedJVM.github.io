// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.federation.PartnerOriginDomain;
import com.keystone.domain.federation.WebhookEndpoint;
import com.keystone.domain.identity.DisplayName;

import java.util.Optional;

public record PartnerRegistrationRequest(String partnerName, String origin, String webhookUri) {
    public DisplayName liftPartnerName() {
        return new DisplayName(partnerName);
    }

    public PartnerOriginDomain liftOrigin() {
        return PartnerOriginDomain.of(origin);
    }

    public Optional<WebhookEndpoint> liftWebhook() {
        return Optional.ofNullable(webhookUri).map(WebhookEndpoint::of);
    }
}
