// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import java.util.List;

public record PlayerMatchView(
    String matchId,
    String state,
    long serverTick,
    long endsAtTick,
    SelfView self,
    List<OpponentView> visibleOpponents,
    List<HitView> recentHits,
    List<PlacementView> outcome
) {}
