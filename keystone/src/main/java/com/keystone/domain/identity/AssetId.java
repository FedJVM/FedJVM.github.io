// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record AssetId(String value) {
    public AssetId {
        IdentifierFormat.requireWellFormed(value, "AssetId");
    }

    public static AssetId of(String value) {
        return new AssetId(value);
    }

    public static AssetId generate() {
        return new AssetId(IdentifierFormat.generate("asset"));
    }

    @Override
    public String toString() {
        return value;
    }
}
