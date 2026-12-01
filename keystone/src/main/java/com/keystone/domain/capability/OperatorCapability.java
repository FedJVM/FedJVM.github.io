// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.capability;

import com.keystone.domain.identity.OperatorId;

import java.util.Objects;

public record OperatorCapability(OperatorId operatorId) implements Capability {
    public OperatorCapability {
        Objects.requireNonNull(operatorId, "operatorId required");
    }

    @Override
    public Actor actor() {
        return new Actor(ActorKind.OPERATOR, operatorId.value());
    }
}
