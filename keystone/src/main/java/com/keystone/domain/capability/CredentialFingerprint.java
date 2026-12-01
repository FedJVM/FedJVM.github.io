// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.capability;

import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Objects;
import java.util.regex.Pattern;

public record CredentialFingerprint(String sha256Hex) {
    private static final Pattern SHA_256_HEX = Pattern.compile("[0-9a-f]{64}");

    public CredentialFingerprint {
        Objects.requireNonNull(sha256Hex, "sha256Hex required");
        if (!SHA_256_HEX.matcher(sha256Hex).matches()) {
            throw new IllegalArgumentException("fingerprint must be 64 lowercase hex characters");
        }
    }

    public boolean matches(CredentialFingerprint presented) {
        return MessageDigest.isEqual(
            HexFormat.of().parseHex(sha256Hex), HexFormat.of().parseHex(presented.sha256Hex));
    }

    @Override
    public String toString() {
        return "sha256:" + sha256Hex.substring(0, 8) + "...";
    }
}
