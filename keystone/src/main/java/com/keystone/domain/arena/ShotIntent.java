// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Objects;
import java.util.Optional;

public record ShotIntent(Vector3 direction, Optional<PlayerId> claimedTarget) {
    public ShotIntent {
        Objects.requireNonNull(direction, "direction required");
        Objects.requireNonNull(claimedTarget, "claimedTarget required");
        Constraints.require(direction.length() >= RaycastVector.MIN_DIRECTION_LENGTH, RuleId.RAY_DIRECTION_NON_ZERO,
            () -> "shot direction cannot be the zero vector");
    }
}
