// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import java.util.List;

public record SpectatorMatchView(
    String matchId,
    String gameId,
    String state,
    long serverTick,
    List<OpponentView> players,
    List<PlacementView> outcome
) {}
