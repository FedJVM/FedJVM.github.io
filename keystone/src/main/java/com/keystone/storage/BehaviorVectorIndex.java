// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.anticheat.Embedding;
import com.keystone.domain.anticheat.TrustScoreVector;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;

import java.util.List;
import java.util.Optional;

public interface BehaviorVectorIndex {
    void upsertSignature(BehaviorSignature signature);

    void storeSessionVector(TrustScoreVector vector);

    List<ScoredSignatureMatch> searchClosestSignatures(Embedding query, int maxMatches);

    Optional<TrustScoreVector> findLatestVector(MatchId matchId, PlayerId playerId);
}
