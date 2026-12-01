// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.federation;

import java.time.Instant;
import java.util.Objects;

public sealed interface PartnerStanding
    permits PartnerStanding.Pending, PartnerStanding.Active, PartnerStanding.Suspended, PartnerStanding.Offboarded {

    record Pending(Instant appliedAt) implements PartnerStanding {
        public Pending {
            Objects.requireNonNull(appliedAt, "appliedAt required");
        }
    }

    record Active(Instant activeSince) implements PartnerStanding {
        public Active {
            Objects.requireNonNull(activeSince, "activeSince required");
        }
    }

    record Suspended(String reason, Instant suspendedAt) implements PartnerStanding {
        public Suspended {
            Objects.requireNonNull(reason, "reason required");
            Objects.requireNonNull(suspendedAt, "suspendedAt required");
        }
    }

    record Offboarded(Instant offboardedAt) implements PartnerStanding {
        public Offboarded {
            Objects.requireNonNull(offboardedAt, "offboardedAt required");
        }
    }
}
