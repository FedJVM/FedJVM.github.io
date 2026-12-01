// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record TradeId(String value) {
    public TradeId {
        IdentifierFormat.requireWellFormed(value, "TradeId");
    }

    public static TradeId of(String value) {
        return new TradeId(value);
    }

    public static TradeId generate() {
        return new TradeId(IdentifierFormat.generate("trade"));
    }

    @Override
    public String toString() {
        return value;
    }
}
