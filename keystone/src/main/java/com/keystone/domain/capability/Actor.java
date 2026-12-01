// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.capability;

import java.util.Objects;

public record Actor(ActorKind kind, String id) {
    public Actor {
        Objects.requireNonNull(kind, "kind required");
        Objects.requireNonNull(id, "id required");
    }

    @Override
    public String toString() {
        return kind + ":" + id;
    }
}
