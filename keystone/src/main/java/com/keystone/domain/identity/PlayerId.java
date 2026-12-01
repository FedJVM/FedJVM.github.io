// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record PlayerId(String value) {
    public PlayerId {
        IdentifierFormat.requireWellFormed(value, "PlayerId");
    }

    public static PlayerId of(String value) {
        return new PlayerId(value);
    }

    public static PlayerId generate() {
        return new PlayerId(IdentifierFormat.generate("player"));
    }

    @Override
    public String toString() {
        return value;
    }
}
