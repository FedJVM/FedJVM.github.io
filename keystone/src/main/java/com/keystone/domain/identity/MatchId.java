// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record MatchId(String value) {
    public MatchId {
        IdentifierFormat.requireWellFormed(value, "MatchId");
    }

    public static MatchId of(String value) {
        return new MatchId(value);
    }

    public static MatchId generate() {
        return new MatchId(IdentifierFormat.generate("match"));
    }

    @Override
    public String toString() {
        return value;
    }
}
