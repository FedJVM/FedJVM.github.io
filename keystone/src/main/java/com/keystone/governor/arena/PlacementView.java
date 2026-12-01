// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

public record PlacementView(String playerId, int rank, int eliminations, int remainingHealth, boolean survived, long rewardUnits) {}
