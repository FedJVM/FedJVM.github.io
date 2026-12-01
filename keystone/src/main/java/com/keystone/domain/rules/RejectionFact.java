// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.rules;

import com.keystone.domain.capability.Actor;
import com.keystone.domain.mutation.ResourceRef;

import java.time.Instant;
import java.util.Objects;

public record RejectionFact(Actor actor, ResourceRef resource, Rejection rejection, Instant rejectedAt) {
    public RejectionFact {
        Objects.requireNonNull(actor, "actor required");
        Objects.requireNonNull(resource, "resource required");
        Objects.requireNonNull(rejection, "rejection required");
        Objects.requireNonNull(rejectedAt, "rejectedAt required");
    }
}
