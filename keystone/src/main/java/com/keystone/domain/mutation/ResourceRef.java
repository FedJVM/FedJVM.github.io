// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.mutation;

import java.util.Objects;

public record ResourceRef(ResourceKind kind, String id) {
    public ResourceRef {
        Objects.requireNonNull(kind, "kind required");
        Objects.requireNonNull(id, "id required");
    }

    public static ResourceRef of(ResourceKind kind, Object identity) {
        return new ResourceRef(kind, identity.toString());
    }

    @Override
    public String toString() {
        return kind + "/" + id;
    }
}
