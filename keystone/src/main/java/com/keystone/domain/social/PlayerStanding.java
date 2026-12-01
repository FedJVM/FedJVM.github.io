// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.social;

import java.time.Instant;
import java.util.Objects;

public sealed interface PlayerStanding permits PlayerStanding.Active, PlayerStanding.Restricted, PlayerStanding.Banned {
    Active ACTIVE = new Active();

    record Active() implements PlayerStanding {}

    record Restricted(String reason, Instant restrictedAt) implements PlayerStanding {
        public Restricted {
            Objects.requireNonNull(reason, "reason required");
            Objects.requireNonNull(restrictedAt, "restrictedAt required");
        }
    }

    record Banned(String reason, Instant bannedAt) implements PlayerStanding {
        public Banned {
            Objects.requireNonNull(reason, "reason required");
            Objects.requireNonNull(bannedAt, "bannedAt required");
        }
    }
}
