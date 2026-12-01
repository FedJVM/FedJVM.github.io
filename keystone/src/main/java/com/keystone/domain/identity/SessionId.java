// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record SessionId(String value) {
    public SessionId {
        IdentifierFormat.requireWellFormed(value, "SessionId");
    }

    public static SessionId of(String value) {
        return new SessionId(value);
    }

    public static SessionId generate() {
        return new SessionId(IdentifierFormat.generate("sess"));
    }

    @Override
    public String toString() {
        return value;
    }
}
