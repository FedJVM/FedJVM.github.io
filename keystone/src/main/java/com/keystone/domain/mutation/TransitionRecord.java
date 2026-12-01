// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.mutation;

import com.keystone.domain.capability.Actor;

import java.time.Instant;
import java.util.Objects;

public record TransitionRecord(
    ResourceRef resource,
    long version,
    String intent,
    Actor actor,
    String stateBefore,
    String stateAfter,
    Instant at
) {
    public static final String NO_PRIOR_STATE = "(none)";

    public TransitionRecord {
        Objects.requireNonNull(resource, "resource required");
        Objects.requireNonNull(intent, "intent required");
        Objects.requireNonNull(actor, "actor required");
        Objects.requireNonNull(stateBefore, "stateBefore required");
        Objects.requireNonNull(stateAfter, "stateAfter required");
        Objects.requireNonNull(at, "at required");
    }
}
