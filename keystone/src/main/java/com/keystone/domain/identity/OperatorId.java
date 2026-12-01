// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record OperatorId(String value) {
    public OperatorId {
        IdentifierFormat.requireWellFormed(value, "OperatorId");
    }

    public static OperatorId of(String value) {
        return new OperatorId(value);
    }

    public static OperatorId generate() {
        return new OperatorId(IdentifierFormat.generate("operator"));
    }

    @Override
    public String toString() {
        return value;
    }
}
