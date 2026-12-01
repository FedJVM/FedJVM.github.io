// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.mutation.PendingTransition;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.mutation.TransitionRecord;

import java.util.List;

public interface TransitionLog {
    TransitionRecord append(PendingTransition transition);

    List<TransitionRecord> findByResource(ResourceRef resource, int limit);

    List<TransitionRecord> findRecent(int limit);
}
