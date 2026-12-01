// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record TenantId(String value) {
    public TenantId {
        IdentifierFormat.requireWellFormed(value, "TenantId");
    }

    public static TenantId of(String value) {
        return new TenantId(value);
    }

    public static TenantId generate() {
        return new TenantId(IdentifierFormat.generate("tenant"));
    }

    @Override
    public String toString() {
        return value;
    }
}
