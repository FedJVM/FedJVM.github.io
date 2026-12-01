// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.mutation;

import com.keystone.domain.capability.Actor;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record Transition<R>(
    ResourceRef resource,
    long version,
    String intent,
    Actor actor,
    Optional<R> before,
    R after,
    Instant at
) {
    public Transition {
        Objects.requireNonNull(resource, "resource required");
        Objects.requireNonNull(intent, "intent required");
        Objects.requireNonNull(actor, "actor required");
        Objects.requireNonNull(before, "before required");
        Objects.requireNonNull(after, "after required");
        Objects.requireNonNull(at, "at required");
    }
}
