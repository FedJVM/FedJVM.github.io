// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.anticheat;

import com.keystone.domain.anticheat.CheatEvidence;

import java.time.Instant;

public record EvidenceView(
    String suspectId,
    String violationCode,
    float anomalyScore,
    long detectedAtTick,
    String detail,
    Instant recordedAt
) {
    public static EvidenceView of(CheatEvidence evidence) {
        return new EvidenceView(
            evidence.suspect().value(),
            evidence.violationCode(),
            evidence.anomalyScore().value(),
            evidence.detectedAtTick().tick(),
            evidence.detail(),
            evidence.recordedAt());
    }
}
