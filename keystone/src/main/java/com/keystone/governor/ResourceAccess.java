// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor;

import com.keystone.domain.mutation.ResourceRef;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

public record ResourceAccess<R>(ResourceRef ref, Supplier<Optional<R>> loader, Consumer<R> saver) {
    public ResourceAccess {
        Objects.requireNonNull(ref, "ref required");
        Objects.requireNonNull(loader, "loader required");
        Objects.requireNonNull(saver, "saver required");
    }
}
