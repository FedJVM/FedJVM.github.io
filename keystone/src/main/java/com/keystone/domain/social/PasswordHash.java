// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.social;

import java.util.Objects;

public record PasswordHash(String encoded) {
    public PasswordHash {
        Objects.requireNonNull(encoded, "encoded required");
    }

    @Override
    public String toString() {
        return "PasswordHash[REDACTED]";
    }
}
