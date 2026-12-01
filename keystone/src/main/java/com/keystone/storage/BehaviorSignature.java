// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.anticheat.Embedding;

import java.util.Objects;

public record BehaviorSignature(String signatureId, String label, Embedding embedding) {
    public BehaviorSignature {
        Objects.requireNonNull(signatureId, "signatureId required");
        Objects.requireNonNull(label, "label required");
        Objects.requireNonNull(embedding, "embedding required");
    }
}
