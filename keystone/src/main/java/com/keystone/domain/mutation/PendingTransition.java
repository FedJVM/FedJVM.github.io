// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.mutation;

import com.keystone.domain.capability.Actor;

import java.time.Instant;

public record PendingTransition(
    ResourceRef resource,
    String intent,
    Actor actor,
    String stateBefore,
    String stateAfter,
    Instant at
) {
    public TransitionRecord withVersion(long version) {
        return new TransitionRecord(resource, version, intent, actor, stateBefore, stateAfter, at);
    }
}
