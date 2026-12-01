// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.anticheat.InputTelemetryResource;
import com.keystone.domain.identity.MatchId;

import java.util.List;
import java.util.Objects;

public record TelemetryBatch(MatchId matchId, List<InputTelemetryResource> samples) {
    public TelemetryBatch {
        Objects.requireNonNull(matchId, "matchId required");
        samples = List.copyOf(samples);
    }
}
