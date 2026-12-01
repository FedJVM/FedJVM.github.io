// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record BundleId(String value) {
    public BundleId {
        IdentifierFormat.requireWellFormed(value, "BundleId");
    }

    public static BundleId of(String value) {
        return new BundleId(value);
    }

    public static BundleId generate() {
        return new BundleId(IdentifierFormat.generate("bundle"));
    }

    @Override
    public String toString() {
        return value;
    }
}
