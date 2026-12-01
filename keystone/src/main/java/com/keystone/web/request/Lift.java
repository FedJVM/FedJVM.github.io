// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Base64;
import java.util.Locale;

final class Lift {
    private Lift() {}

    static <E extends Enum<E>> E enumValue(Class<E> enumType, String raw, String fieldName) {
        Constraints.requirePresent(raw, fieldName);
        try {
            return Enum.valueOf(enumType, raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            throw new ConstraintViolation(RuleId.REQUIRED_FIELD, fieldName + " has an unknown value: " + raw);
        }
    }

    static byte[] base64(String raw, String fieldName) {
        Constraints.requirePresent(raw, fieldName);
        try {
            return Base64.getDecoder().decode(raw);
        } catch (IllegalArgumentException malformed) {
            throw new ConstraintViolation(RuleId.ENCODING_FORMAT, fieldName + " is not valid Base64");
        }
    }

    static URI uri(String raw, String fieldName) {
        Constraints.requirePresent(raw, fieldName);
        try {
            return new URI(raw);
        } catch (URISyntaxException malformed) {
            throw new ConstraintViolation(RuleId.EXTERNAL_URI_SAFETY, fieldName + " is not a valid URI");
        }
    }
}
