// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.anticheat;

import com.keystone.domain.anticheat.VerdictCase;

import java.time.Instant;

public record PlayerVerdictView(
    String verdictId,
    String matchId,
    String stage,
    boolean isAppealRequested,
    String reviewNote,
    Instant openedAt
) {
    public static PlayerVerdictView of(VerdictCase verdictCase) {
        return new PlayerVerdictView(
            verdictCase.verdictId().value(),
            verdictCase.matchId().value(),
            verdictCase.describeState(),
            VerdictCaseView.isAppealRequested(verdictCase.stage()),
            VerdictCaseView.reviewNote(verdictCase.stage()),
            verdictCase.openedAt());
    }
}
