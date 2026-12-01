// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record RulesetId(String value) {
    public RulesetId {
        IdentifierFormat.requireWellFormed(value, "RulesetId");
    }

    public static RulesetId of(String value) {
        return new RulesetId(value);
    }

    public static RulesetId generate() {
        return new RulesetId(IdentifierFormat.generate("ruleset"));
    }

    @Override
    public String toString() {
        return value;
    }
}
