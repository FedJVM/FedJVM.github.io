// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record ItemId(String value) {
    public ItemId {
        IdentifierFormat.requireWellFormed(value, "ItemId");
    }

    public static ItemId of(String value) {
        return new ItemId(value);
    }

    public static ItemId generate() {
        return new ItemId(IdentifierFormat.generate("item"));
    }

    @Override
    public String toString() {
        return value;
    }
}
