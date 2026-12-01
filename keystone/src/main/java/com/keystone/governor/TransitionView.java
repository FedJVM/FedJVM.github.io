// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor;

import com.keystone.domain.mutation.TransitionRecord;

import java.time.Instant;

public record TransitionView(
    String resourceKind,
    String resourceId,
    long version,
    String intent,
    String actor,
    String stateBefore,
    String stateAfter,
    Instant at
) {
    public static TransitionView of(TransitionRecord record) {
        return new TransitionView(
            record.resource().kind().name(),
            record.resource().id(),
            record.version(),
            record.intent(),
            record.actor().toString(),
            record.stateBefore(),
            record.stateAfter(),
            record.at());
    }
}
