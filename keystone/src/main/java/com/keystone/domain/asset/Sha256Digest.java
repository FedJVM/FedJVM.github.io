// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

public record Sha256Digest(String hex) {
    private static final Pattern SHA_256_HEX = Pattern.compile("[0-9a-f]{64}");

    public Sha256Digest {
        Constraints.requirePresent(hex, "sha256");
        Constraints.require(SHA_256_HEX.matcher(hex).matches(), RuleId.SRI_FORMAT,
            () -> "sha256 digests are 64 lowercase hex characters");
    }

    public static Sha256Digest compute(byte[] content) {
        try {
            return new Sha256Digest(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content)));
        } catch (NoSuchAlgorithmException missingAlgorithm) {
            throw new IllegalStateException("SHA-256 unavailable", missingAlgorithm);
        }
    }
}
