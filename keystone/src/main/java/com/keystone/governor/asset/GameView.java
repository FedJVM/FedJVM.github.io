// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.domain.game.GameResource;

import java.time.Instant;

public record GameView(String gameId, String title, String ownerDeveloperId, Instant registeredAt) {
    public static GameView of(GameResource game) {
        return new GameView(game.gameId().value(), game.title().value(), game.owner().value(), game.registeredAt());
    }
}
