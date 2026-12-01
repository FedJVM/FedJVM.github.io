// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.federation;

import java.util.Objects;

public record WebhookSigningKey(String secret) {
    public static final int MIN_LENGTH = 32;

    public WebhookSigningKey {
        Objects.requireNonNull(secret, "secret required");
        if (secret.length() < MIN_LENGTH) {
            throw new IllegalArgumentException("webhook signing keys are at least " + MIN_LENGTH + " characters");
        }
    }

    @Override
    public String toString() {
        return "WebhookSigningKey[REDACTED]";
    }
}
