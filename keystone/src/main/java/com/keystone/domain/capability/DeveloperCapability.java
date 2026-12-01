// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.capability;

import com.keystone.domain.identity.DeveloperId;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.util.Objects;

public record DeveloperCapability(DeveloperId developerId) implements Capability {
    public DeveloperCapability {
        Objects.requireNonNull(developerId, "developerId required");
    }

    @Override
    public Actor actor() {
        return new Actor(ActorKind.DEVELOPER, developerId.value());
    }

    public void requireOwner(DeveloperId owner) {
        if (!developerId.equals(owner)) {
            throw new ConstraintViolation(RuleId.CAPABILITY_SCOPE,
                "developer " + developerId + " does not own this game");
        }
    }
}
