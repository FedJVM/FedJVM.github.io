// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

public record GameId(String value) {
    public GameId {
        IdentifierFormat.requireWellFormed(value, "GameId");
    }

    public static GameId of(String value) {
        return new GameId(value);
    }

    public static GameId generate() {
        return new GameId(IdentifierFormat.generate("game"));
    }

    @Override
    public String toString() {
        return value;
    }
}
