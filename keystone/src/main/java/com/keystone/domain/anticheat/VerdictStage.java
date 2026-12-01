// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.anticheat;

import com.keystone.domain.identity.OperatorId;

import java.time.Instant;
import java.util.Objects;

public sealed interface VerdictStage
    permits VerdictStage.Watch, VerdictStage.Quarantined, VerdictStage.Upheld, VerdictStage.Overturned {

    default boolean isOpen() {
        return this instanceof Watch || this instanceof Quarantined;
    }

    record Watch(Instant since) implements VerdictStage {
        public Watch {
            Objects.requireNonNull(since, "since required");
        }
    }

    record Quarantined(Instant quarantinedAt, boolean isAppealRequested) implements VerdictStage {
        public Quarantined {
            Objects.requireNonNull(quarantinedAt, "quarantinedAt required");
        }
    }

    record Upheld(OperatorId reviewer, String note, Instant reviewedAt) implements VerdictStage {
        public Upheld {
            Objects.requireNonNull(reviewer, "reviewer required");
            Objects.requireNonNull(note, "note required");
            Objects.requireNonNull(reviewedAt, "reviewedAt required");
        }
    }

    record Overturned(OperatorId reviewer, String note, Instant reviewedAt) implements VerdictStage {
        public Overturned {
            Objects.requireNonNull(reviewer, "reviewer required");
            Objects.requireNonNull(note, "note required");
            Objects.requireNonNull(reviewedAt, "reviewedAt required");
        }
    }
}
