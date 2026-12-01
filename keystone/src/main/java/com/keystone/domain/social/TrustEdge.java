// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.social;

import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.time.Instant;
import java.util.Objects;

public record TrustEdge(PlayerId peer, float collusionWeight, Instant updatedAt) {
    public static final float MIN_COLLUSION_WEIGHT = 0.0f;
    public static final float MAX_COLLUSION_WEIGHT = 1.0f;

    public TrustEdge {
        Objects.requireNonNull(peer, "peer required");
        Objects.requireNonNull(updatedAt, "updatedAt required");
        Constraints.requireUnitInterval(collusionWeight, RuleId.WEIGHT_RANGE, "collusionWeight");
    }

    public static TrustEdge firstContact(PlayerId peer, Instant at) {
        return new TrustEdge(peer, MIN_COLLUSION_WEIGHT, at);
    }

    public TrustEdge withAddedCollusionWeight(float weightDelta, Instant at) {
        return new TrustEdge(peer, Math.clamp(collusionWeight + weightDelta, MIN_COLLUSION_WEIGHT, MAX_COLLUSION_WEIGHT), at);
    }
}
