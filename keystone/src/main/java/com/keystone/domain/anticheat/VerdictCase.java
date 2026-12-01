// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.anticheat;

import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.OperatorId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.VerdictId;
import com.keystone.domain.mutation.DescribesState;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record VerdictCase(
    VerdictId verdictId,
    PlayerId suspect,
    MatchId matchId,
    VerdictStage stage,
    List<CheatEvidence> evidence,
    Instant openedAt
) implements DescribesState {
    public static final int MAX_EVIDENCE_ITEMS = 256;

    public VerdictCase {
        Objects.requireNonNull(verdictId, "verdictId required");
        Objects.requireNonNull(suspect, "suspect required");
        Objects.requireNonNull(matchId, "matchId required");
        Objects.requireNonNull(stage, "stage required");
        Objects.requireNonNull(openedAt, "openedAt required");
        evidence = List.copyOf(evidence);
        if (evidence.isEmpty()) {
            throw new ConstraintViolation(RuleId.VERDICT_CONSISTENCY, "a verdict case needs at least one piece of evidence");
        }
    }

    public static VerdictCase open(PlayerId suspect, MatchId matchId, CheatEvidence firstEvidence, Instant at) {
        return new VerdictCase(VerdictId.generate(), suspect, matchId, new VerdictStage.Watch(at), List.of(firstEvidence), at);
    }

    public VerdictCase addEvidence(CheatEvidence newEvidence) {
        requireOpen("add evidence to");
        List<CheatEvidence> combined = new ArrayList<>(evidence);
        combined.add(newEvidence);
        int overflow = combined.size() - MAX_EVIDENCE_ITEMS;
        return withEvidence(overflow > 0 ? combined.subList(overflow, combined.size()) : combined);
    }

    public VerdictCase escalateToQuarantine(Instant at) {
        return switch (stage) {
            case VerdictStage.Watch watch -> withStage(new VerdictStage.Quarantined(at, false));
            case VerdictStage.Quarantined quarantined -> this;
            default -> throw illegalTransition("quarantine");
        };
    }

    public VerdictCase requestAppeal() {
        if (stage instanceof VerdictStage.Quarantined quarantined) {
            return withStage(new VerdictStage.Quarantined(quarantined.quarantinedAt(), true));
        }
        throw illegalTransition("appeal");
    }

    public VerdictCase uphold(OperatorId reviewer, String note, Instant at) {
        requireQuarantined("uphold");
        return withStage(new VerdictStage.Upheld(reviewer, note, at));
    }

    public VerdictCase overturn(OperatorId reviewer, String note, Instant at) {
        requireQuarantined("overturn");
        return withStage(new VerdictStage.Overturned(reviewer, note, at));
    }

    public boolean isQuarantined() {
        return stage instanceof VerdictStage.Quarantined;
    }

    @Override
    public String describeState() {
        return stage.getClass().getSimpleName();
    }

    private void requireOpen(String transitionName) {
        if (!stage.isOpen()) {
            throw illegalTransition(transitionName);
        }
    }

    private void requireQuarantined(String transitionName) {
        if (!isQuarantined()) {
            throw illegalTransition(transitionName);
        }
    }

    private VerdictCase withStage(VerdictStage nextStage) {
        return new VerdictCase(verdictId, suspect, matchId, nextStage, evidence, openedAt);
    }

    private VerdictCase withEvidence(List<CheatEvidence> nextEvidence) {
        return new VerdictCase(verdictId, suspect, matchId, stage, nextEvidence, openedAt);
    }

    private ConstraintViolation illegalTransition(String transitionName) {
        return new ConstraintViolation(RuleId.VERDICT_STATE,
            "cannot " + transitionName + " verdict " + verdictId + " in stage " + describeState());
    }
}
