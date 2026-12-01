// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.anticheat;

import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.SessionId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.time.Instant;
import java.util.Objects;

public record TrustScoreVector(
    SessionId sessionId,
    PlayerId playerId,
    MatchId matchId,
    Embedding actionSequenceEmbedding,
    AnomalyScore anomalyScore,
    VerdictThresholds thresholds,
    VerdictState verdictState,
    Instant evaluatedAt
) {
    public TrustScoreVector {
        Objects.requireNonNull(sessionId, "sessionId required");
        Objects.requireNonNull(playerId, "playerId required");
        Objects.requireNonNull(matchId, "matchId required");
        Objects.requireNonNull(actionSequenceEmbedding, "actionSequenceEmbedding required");
        Objects.requireNonNull(anomalyScore, "anomalyScore required");
        Objects.requireNonNull(thresholds, "thresholds required");
        Objects.requireNonNull(verdictState, "verdictState required");
        Objects.requireNonNull(evaluatedAt, "evaluatedAt required");
        VerdictState expected = thresholds.classify(anomalyScore);
        Constraints.require(verdictState == expected, RuleId.VERDICT_CONSISTENCY,
            () -> "verdict " + verdictState + " disagrees with score " + anomalyScore.value() + " (expected " + expected + ")");
    }

    public static TrustScoreVector evaluate(
        SessionId sessionId,
        PlayerId playerId,
        MatchId matchId,
        Embedding embedding,
        AnomalyScore score,
        VerdictThresholds thresholds,
        Instant at
    ) {
        return new TrustScoreVector(sessionId, playerId, matchId, embedding, score, thresholds, thresholds.classify(score), at);
    }
}
