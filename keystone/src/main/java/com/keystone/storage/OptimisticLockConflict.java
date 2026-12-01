// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

public final class OptimisticLockConflict extends RuntimeException {
    public OptimisticLockConflict(String resourceDescription, long expectedVersion, long presentedVersion) {
        super("Optimistic lock conflict on %s: expected version %d but got %d"
            .formatted(resourceDescription, expectedVersion, presentedVersion));
    }
}
