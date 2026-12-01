// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.game;

import com.keystone.domain.capability.CredentialFingerprint;
import com.keystone.domain.identity.DeveloperId;
import com.keystone.domain.identity.DisplayName;
import com.keystone.domain.mutation.DescribesState;

import java.time.Instant;
import java.util.Objects;

public record DeveloperAccount(
    DeveloperId developerId,
    DisplayName displayName,
    CredentialFingerprint apiKeyFingerprint,
    Instant registeredAt
) implements DescribesState {
    public DeveloperAccount {
        Objects.requireNonNull(developerId, "developerId required");
        Objects.requireNonNull(displayName, "displayName required");
        Objects.requireNonNull(apiKeyFingerprint, "apiKeyFingerprint required");
        Objects.requireNonNull(registeredAt, "registeredAt required");
    }

    @Override
    public String describeState() {
        return "Registered";
    }
}
