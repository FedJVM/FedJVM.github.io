// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

public final class CryptographicDigests {
    private static final String SHA_256 = "SHA-256";
    private static final String HMAC_SHA_256 = "HmacSHA256";

    private CryptographicDigests() {}

    public static String computeSha256Hex(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(SHA_256).digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException unavailable) {
            throw new IllegalStateException(SHA_256 + " unavailable", unavailable);
        }
    }

    public static String signHmacSha256(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA_256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA_256));
            byte[] signature = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (GeneralSecurityException signingFailure) {
            throw new IllegalStateException(HMAC_SHA_256 + " signing error", signingFailure);
        }
    }

    public static String signHmacSha256Hex(String payload, String secret) {
        return HexFormat.of().formatHex(Base64.getUrlDecoder().decode(signHmacSha256(payload, secret)));
    }

    public static boolean isSameSignature(String expected, String presented) {
        if (expected == null || presented == null) {
            return false;
        }
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), presented.getBytes(StandardCharsets.UTF_8));
    }
}
