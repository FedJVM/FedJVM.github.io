// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.util.UUID;
import java.util.regex.Pattern;

final class IdentifierFormat {
    private static final Pattern WELL_FORMED = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,95}");

    private IdentifierFormat() {}

    static String requireWellFormed(String value, String identifierKind) {
        if (value == null || !WELL_FORMED.matcher(value).matches()) {
            throw new ConstraintViolation(RuleId.IDENTIFIER_FORMAT,
                identifierKind + " must be 1-96 characters of letters, digits, '.', '_', ':' or '-'");
        }
        return value;
    }

    static String generate(String prefix) {
        return prefix + "-" + UUID.randomUUID();
    }
}
