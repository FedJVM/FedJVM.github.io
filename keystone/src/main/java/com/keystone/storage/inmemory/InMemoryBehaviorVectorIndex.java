// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage.inmemory;

import com.keystone.domain.anticheat.Embedding;
import com.keystone.domain.anticheat.TrustScoreVector;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.storage.BehaviorSignature;
import com.keystone.storage.BehaviorVectorIndex;
import com.keystone.storage.ScoredSignatureMatch;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@InMemoryInfrastructure
public class InMemoryBehaviorVectorIndex implements BehaviorVectorIndex {
    private record VectorKey(MatchId matchId, PlayerId playerId) {}

    private final Map<String, BehaviorSignature> signaturesById = new ConcurrentHashMap<>();
    private final Map<VectorKey, TrustScoreVector> latestVectorByKey = new ConcurrentHashMap<>();

    public InMemoryBehaviorVectorIndex() {
        upsertSignature(new BehaviorSignature("sig-aimbot-snap-v1", "AIMBOT_SNAP_LOCK", Embedding.of(0.98f, 0.85f, 0.90f, 0.60f)));
        upsertSignature(new BehaviorSignature("sig-macro-trigger-v1", "ROBOTIC_MACRO_SCRIPT", Embedding.of(0.40f, 0.99f, 0.98f, 0.50f)));
        upsertSignature(new BehaviorSignature("sig-headless-bot-v1", "HEADLESS_PACKET_BOT", Embedding.of(0.92f, 0.95f, 0.88f, 0.95f)));
    }

    @Override
    public void upsertSignature(BehaviorSignature signature) {
        signaturesById.put(signature.signatureId(), signature);
    }

    @Override
    public void storeSessionVector(TrustScoreVector vector) {
        latestVectorByKey.put(new VectorKey(vector.matchId(), vector.playerId()), vector);
    }

    @Override
    public List<ScoredSignatureMatch> searchClosestSignatures(Embedding query, int maxMatches) {
        return signaturesById.values().stream()
            .map(signature -> new ScoredSignatureMatch(signature, query.cosineSimilarityTo(signature.embedding())))
            .sorted(Comparator.comparing(ScoredSignatureMatch::cosineSimilarity).reversed())
            .limit(maxMatches)
            .toList();
    }

    @Override
    public Optional<TrustScoreVector> findLatestVector(MatchId matchId, PlayerId playerId) {
        return Optional.ofNullable(latestVectorByKey.get(new VectorKey(matchId, playerId)));
    }
}
