// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.anticheat;

import jdk.incubator.vector.FloatVector;
import jdk.incubator.vector.VectorOperators;
import jdk.incubator.vector.VectorSpecies;

final class EmbeddingSimilarity {
    private static final VectorSpecies<Float> SPECIES = FloatVector.SPECIES_PREFERRED;
    private static final float MIN_NORM_PRODUCT = 1e-8f;

    private EmbeddingSimilarity() {}

    static float cosineSimilaritySimd(float[] firstEmbedding, float[] secondEmbedding) {
        if (firstEmbedding.length != secondEmbedding.length || firstEmbedding.length == 0) {
            throw new IllegalArgumentException("Vector dimensions must match and be non-empty");
        }
        int length = firstEmbedding.length;
        int vectorizedBound = SPECIES.loopBound(length);

        var dotProductLanes = FloatVector.zero(SPECIES);
        var firstSquaredLanes = FloatVector.zero(SPECIES);
        var secondSquaredLanes = FloatVector.zero(SPECIES);

        int index = 0;
        for (; index < vectorizedBound; index += SPECIES.length()) {
            var firstLanes = FloatVector.fromArray(SPECIES, firstEmbedding, index);
            var secondLanes = FloatVector.fromArray(SPECIES, secondEmbedding, index);
            dotProductLanes = firstLanes.fma(secondLanes, dotProductLanes);
            firstSquaredLanes = firstLanes.fma(firstLanes, firstSquaredLanes);
            secondSquaredLanes = secondLanes.fma(secondLanes, secondSquaredLanes);
        }

        float dotProduct = dotProductLanes.reduceLanes(VectorOperators.ADD);
        float firstSquaredNorm = firstSquaredLanes.reduceLanes(VectorOperators.ADD);
        float secondSquaredNorm = secondSquaredLanes.reduceLanes(VectorOperators.ADD);

        for (; index < length; index++) {
            dotProduct += firstEmbedding[index] * secondEmbedding[index];
            firstSquaredNorm += firstEmbedding[index] * firstEmbedding[index];
            secondSquaredNorm += secondEmbedding[index] * secondEmbedding[index];
        }

        float normProduct = (float) (Math.sqrt(firstSquaredNorm) * Math.sqrt(secondSquaredNorm));
        return normProduct < MIN_NORM_PRODUCT ? 0f : dotProduct / normProduct;
    }
}
