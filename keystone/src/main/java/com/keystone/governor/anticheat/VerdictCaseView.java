// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.anticheat;

import com.keystone.domain.anticheat.VerdictCase;
import com.keystone.domain.anticheat.VerdictStage;

import java.time.Instant;
import java.util.List;

public record VerdictCaseView(
    String verdictId,
    String suspectId,
    String matchId,
    String stage,
    boolean isAppealRequested,
    String reviewNote,
    List<EvidenceView> evidence,
    Instant openedAt
) {
    public static VerdictCaseView of(VerdictCase verdictCase) {
        return new VerdictCaseView(
            verdictCase.verdictId().value(),
            verdictCase.suspect().value(),
            verdictCase.matchId().value(),
            verdictCase.describeState(),
            isAppealRequested(verdictCase.stage()),
            reviewNote(verdictCase.stage()),
            verdictCase.evidence().stream().map(EvidenceView::of).toList(),
            verdictCase.openedAt());
    }

    static boolean isAppealRequested(VerdictStage stage) {
        return stage instanceof VerdictStage.Quarantined quarantined && quarantined.isAppealRequested();
    }

    static String reviewNote(VerdictStage stage) {
        return switch (stage) {
            case VerdictStage.Upheld upheld -> upheld.note();
            case VerdictStage.Overturned overturned -> overturned.note();
            default -> null;
        };
    }
}
