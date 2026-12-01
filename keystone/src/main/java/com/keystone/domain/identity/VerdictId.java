// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record VerdictId(String value) {
    public VerdictId {
        IdentifierFormat.requireWellFormed(value, "VerdictId");
    }

    public static VerdictId of(String value) {
        return new VerdictId(value);
    }

    public static VerdictId generate() {
        return new VerdictId(IdentifierFormat.generate("verdict"));
    }

    @Override
    public String toString() {
        return value;
    }
}
