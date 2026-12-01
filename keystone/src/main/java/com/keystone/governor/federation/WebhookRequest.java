// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.federation;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;

public record WebhookRequest(URI uri, Map<String, String> headers, String body, Duration timeout) {
    public WebhookRequest {
        Objects.requireNonNull(uri, "uri required");
        Objects.requireNonNull(body, "body required");
        Objects.requireNonNull(timeout, "timeout required");
        headers = Map.copyOf(headers);
    }
}
