// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record IntentId(String value) {
    public IntentId {
        IdentifierFormat.requireWellFormed(value, "IntentId");
    }

    public static IntentId of(String value) {
        return new IntentId(value);
    }

    public static IntentId generate() {
        return new IntentId(IdentifierFormat.generate("intent"));
    }

    @Override
    public String toString() {
        return value;
    }
}
