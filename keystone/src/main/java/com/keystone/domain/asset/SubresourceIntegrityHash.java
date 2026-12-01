// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public record SubresourceIntegrityHash(String sha384) {
    private static final String PREFIX = "sha384-";
    private static final String DIGEST_ALGORITHM = "SHA-384";
    private static final int DIGEST_BYTE_LENGTH = 48;
    private static final int BASE64_DIGEST_LENGTH = 64;

    public SubresourceIntegrityHash {
        Constraints.requirePresent(sha384, "sha384");
        Constraints.require(sha384.startsWith(PREFIX), RuleId.SRI_FORMAT,
            () -> "SRI hash must start with '" + PREFIX + "'");
        String base64Digest = sha384.substring(PREFIX.length());
        Constraints.require(base64Digest.length() == BASE64_DIGEST_LENGTH, RuleId.SRI_FORMAT,
            () -> "SHA-384 Base64 digest must be exactly " + BASE64_DIGEST_LENGTH + " characters");
        Constraints.require(decodeBase64(base64Digest).length == DIGEST_BYTE_LENGTH, RuleId.SRI_FORMAT,
            () -> "decoded SHA-384 digest must be exactly " + DIGEST_BYTE_LENGTH + " bytes");
    }

    public static SubresourceIntegrityHash compute(byte[] content) {
        try {
            byte[] digest = MessageDigest.getInstance(DIGEST_ALGORITHM).digest(content);
            return new SubresourceIntegrityHash(PREFIX + Base64.getEncoder().encodeToString(digest));
        } catch (NoSuchAlgorithmException missingAlgorithm) {
            throw new IllegalStateException(DIGEST_ALGORITHM + " unavailable", missingAlgorithm);
        }
    }

    public String base64Digest() {
        return sha384.substring(PREFIX.length());
    }

    private static byte[] decodeBase64(String base64Digest) {
        try {
            return Base64.getDecoder().decode(base64Digest);
        } catch (IllegalArgumentException invalidBase64) {
            throw new ConstraintViolation(RuleId.SRI_FORMAT, "SRI digest is not valid Base64");
        }
    }
}
