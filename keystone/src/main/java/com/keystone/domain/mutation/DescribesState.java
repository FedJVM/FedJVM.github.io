// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.mutation;

public interface DescribesState {
    String describeState();

    static String describe(Object resource) {
        if (resource instanceof DescribesState described) {
            return described.describeState();
        }
        return resource.getClass().getSimpleName();
    }
}
