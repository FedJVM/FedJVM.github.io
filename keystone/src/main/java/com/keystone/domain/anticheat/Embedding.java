// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.anticheat;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Arrays;
import java.util.Objects;

public final class Embedding {
    public static final int DIMENSION = 4;

    private final float[] components;

    private Embedding(float[] components) {
        this.components = components;
    }

    public static Embedding of(float... components) {
        Objects.requireNonNull(components, "components required");
        Constraints.require(components.length == DIMENSION, RuleId.EMBEDDING_DIMENSION,
            () -> "embeddings have exactly " + DIMENSION + " components, got " + components.length);
        for (float component : components) {
            Constraints.requireFinite(component, "embedding component");
        }
        return new Embedding(Arrays.copyOf(components, components.length));
    }

    public float[] toArray() {
        return Arrays.copyOf(components, components.length);
    }

    public float cosineSimilarityTo(Embedding other) {
        return EmbeddingSimilarity.cosineSimilaritySimd(components, other.components);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Embedding embedding && Arrays.equals(components, embedding.components);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(components);
    }

    @Override
    public String toString() {
        return "Embedding" + Arrays.toString(components);
    }
}
