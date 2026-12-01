// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.security;

import com.keystone.domain.capability.CredentialFingerprint;

import java.util.Objects;

public record RedactedSecret(String rawSecret) {
    private static final int VISIBLE_FINGERPRINT_LENGTH = 8;

    public RedactedSecret {
        Objects.requireNonNull(rawSecret, "rawSecret cannot be null");
    }

    public CredentialFingerprint fingerprint() {
        return new CredentialFingerprint(CryptographicDigests.computeSha256Hex(rawSecret));
    }

    public String fingerprintPrefix() {
        return fingerprint().sha256Hex().substring(0, VISIBLE_FINGERPRINT_LENGTH);
    }

    @Override
    public String toString() {
        return "RedactedSecret[sha256:" + fingerprintPrefix() + "...]";
    }
}
