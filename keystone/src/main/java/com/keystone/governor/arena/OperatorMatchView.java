// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.governor.anticheat.EvidenceView;

import java.util.List;
import java.util.Map;

public record OperatorMatchView(
    String matchId,
    String gameId,
    String state,
    String rulesetId,
    float gravityMultiplier,
    int matchDurationSeconds,
    Long physicsSeed,
    Long serverTick,
    Map<String, String> rosterOrigins,
    List<SelfView> entities,
    EvidenceView evidence,
    List<PlacementView> outcome
) {}
