// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.federation;

import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.net.URI;
import java.net.URISyntaxException;

public record WebhookEndpoint(URI uri) {
    public WebhookEndpoint {
        Constraints.requirePresent(uri, "webhookUri");
        URI candidate = uri;
        Constraints.require("https".equalsIgnoreCase(candidate.getScheme()) && candidate.getHost() != null
                && candidate.getUserInfo() == null && candidate.getFragment() == null,
            RuleId.EXTERNAL_URI_SAFETY, () -> "webhook endpoints must be https URLs without credentials or fragments");
    }

    public static WebhookEndpoint of(String uri) {
        try {
            return new WebhookEndpoint(new URI(Constraints.requirePresent(uri, "webhookUri")));
        } catch (URISyntaxException malformed) {
            throw new ConstraintViolation(RuleId.EXTERNAL_URI_SAFETY, "webhook URI is malformed");
        }
    }
}
