// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.identity.PlayerId;

import java.util.Objects;

public record Placement(PlayerId playerId, int rank, int eliminations, int remainingHealth, boolean survived) {
    public static final int WINNING_RANK = 1;

    public Placement {
        Objects.requireNonNull(playerId, "playerId required");
        if (rank < WINNING_RANK) {
            throw new IllegalArgumentException("rank starts at " + WINNING_RANK);
        }
    }

    public boolean isWinner() {
        return rank == WINNING_RANK;
    }
}
