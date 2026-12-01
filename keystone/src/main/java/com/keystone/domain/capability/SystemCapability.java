// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.capability;

import java.util.Objects;

public record SystemCapability(String component) implements Capability {
    public static final SystemCapability PUBLIC_REGISTRATION = new SystemCapability("public-registration");

    public SystemCapability {
        Objects.requireNonNull(component, "component required");
    }

    @Override
    public Actor actor() {
        return new Actor(ActorKind.SYSTEM, component);
    }
}
