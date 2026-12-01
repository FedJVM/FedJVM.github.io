// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record DeveloperId(String value) {
    public DeveloperId {
        IdentifierFormat.requireWellFormed(value, "DeveloperId");
    }

    public static DeveloperId of(String value) {
        return new DeveloperId(value);
    }

    public static DeveloperId generate() {
        return new DeveloperId(IdentifierFormat.generate("dev"));
    }

    @Override
    public String toString() {
        return value;
    }
}
