// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.security;

import java.security.SecureRandom;
import java.util.Base64;

public final class SecretGenerator {
    public static final String PARTNER_KEY_PREFIX = "ksp_";
    public static final String DEVELOPER_KEY_PREFIX = "ksd_";
    public static final String WEBHOOK_KEY_PREFIX = "ksw_";
    private static final int SECRET_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private SecretGenerator() {}

    public static RedactedSecret generate(String prefix) {
        byte[] secretBytes = new byte[SECRET_BYTES];
        RANDOM.nextBytes(secretBytes);
        return new RedactedSecret(prefix + Base64.getUrlEncoder().withoutPadding().encodeToString(secretBytes));
    }
}
