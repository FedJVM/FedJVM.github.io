// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.mutation;

import com.keystone.domain.capability.Capability;

@FunctionalInterface
public interface Mutator<R, I, C extends Capability> {
    R apply(R current, I validatedIntent, C capability);
}
