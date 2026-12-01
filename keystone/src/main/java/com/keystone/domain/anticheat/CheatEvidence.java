// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.anticheat;

import com.keystone.domain.arena.ServerTick;
import com.keystone.domain.identity.PlayerId;

import java.time.Instant;
import java.util.Objects;

public record CheatEvidence(
    PlayerId suspect,
    String violationCode,
    AnomalyScore anomalyScore,
    ServerTick detectedAtTick,
    String detail,
    Instant recordedAt
) {
    public CheatEvidence {
        Objects.requireNonNull(suspect, "suspect required");
        Objects.requireNonNull(violationCode, "violationCode required");
        Objects.requireNonNull(anomalyScore, "anomalyScore required");
        Objects.requireNonNull(detectedAtTick, "detectedAtTick required");
        Objects.requireNonNull(detail, "detail required");
        Objects.requireNonNull(recordedAt, "recordedAt required");
    }
}
