// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.util.Locale;

public enum AssetTier {
    FULL,
    LIGHTWEIGHT;

    private static final String LITE_CLIENT_MODE = "LITE";

    public static AssetTier fromClientMode(String clientMode) {
        String normalizedMode = clientMode == null ? "" : clientMode.toUpperCase(Locale.ROOT);
        return switch (normalizedMode) {
            case LITE_CLIENT_MODE, "LIGHTWEIGHT" -> LIGHTWEIGHT;
            case "FULL" -> FULL;
            default -> throw new ConstraintViolation(RuleId.REQUIRED_FIELD, "mode must be FULL or LITE");
        };
    }
}
