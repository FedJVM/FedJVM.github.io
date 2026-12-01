// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.security;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.social.PasswordHash;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class PasswordHasher {
    public static final int MIN_PASSWORD_LENGTH = 10;
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String SCHEME = "pbkdf2-sha256";
    private static final int ITERATIONS = 210_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final String FIELD_SEPARATOR = "\\$";
    private static final int ENCODED_FIELD_COUNT = 4;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {}

    public static PasswordHash hash(String rawPassword) {
        Constraints.requirePresent(rawPassword, "password");
        Constraints.require(rawPassword.length() >= MIN_PASSWORD_LENGTH, RuleId.PASSWORD_STRENGTH,
            () -> "passwords need at least " + MIN_PASSWORD_LENGTH + " characters");
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        byte[] derivedKey = derive(rawPassword, salt, ITERATIONS);
        Base64.Encoder encoder = Base64.getEncoder();
        return new PasswordHash(String.join("$", SCHEME, Integer.toString(ITERATIONS),
            encoder.encodeToString(salt), encoder.encodeToString(derivedKey)));
    }

    public static boolean matches(String rawPassword, PasswordHash storedHash) {
        String[] fields = storedHash.encoded().split(FIELD_SEPARATOR);
        if (rawPassword == null || fields.length != ENCODED_FIELD_COUNT || !SCHEME.equals(fields[0])) {
            return false;
        }
        Base64.Decoder decoder = Base64.getDecoder();
        byte[] expectedKey = decoder.decode(fields[3]);
        byte[] presentedKey = derive(rawPassword, decoder.decode(fields[2]), Integer.parseInt(fields[1]));
        return MessageDigest.isEqual(expectedKey, presentedKey);
    }

    private static byte[] derive(String rawPassword, byte[] salt, int iterations) {
        try {
            PBEKeySpec keySpec = new PBEKeySpec(rawPassword.toCharArray(), salt, iterations, KEY_BITS);
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(keySpec).getEncoded();
        } catch (GeneralSecurityException unavailable) {
            throw new IllegalStateException(ALGORITHM + " unavailable", unavailable);
        }
    }
}
