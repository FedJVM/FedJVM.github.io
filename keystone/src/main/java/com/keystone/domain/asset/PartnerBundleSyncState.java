// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import com.keystone.domain.identity.BundleId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public sealed interface PartnerBundleSyncState
    permits PartnerBundleSyncState.Staged,
            PartnerBundleSyncState.Published,
            PartnerBundleSyncState.FederatedLive,
            PartnerBundleSyncState.Retired {

    record Staged(Instant stagedAt) implements PartnerBundleSyncState {
        public Staged {
            Objects.requireNonNull(stagedAt, "stagedAt required");
        }

        public Published verifyIntegrityAndSign(ReleaseSignature signature, Instant at) {
            return new Published(signature, at);
        }
    }

    record Published(ReleaseSignature signature, Instant publishedAt) implements PartnerBundleSyncState {
        public Published {
            Objects.requireNonNull(signature, "signature required");
            Objects.requireNonNull(publishedAt, "publishedAt required");
        }

        public FederatedLive broadcastDeltaToTenants(Rollout rollout, Instant at) {
            return new FederatedLive(signature, rollout, at);
        }
    }

    record FederatedLive(ReleaseSignature signature, Rollout rollout, Instant liveSince) implements PartnerBundleSyncState {
        public FederatedLive {
            Objects.requireNonNull(signature, "signature required");
            Objects.requireNonNull(rollout, "rollout required");
            Objects.requireNonNull(liveSince, "liveSince required");
        }

        public FederatedLive widenRollout(Rollout addition) {
            return new FederatedLive(signature, rollout.widenedBy(addition), liveSince);
        }

        public Retired deprecateVersion(Optional<BundleId> replacement, Instant at) {
            return new Retired(signature, replacement, at);
        }
    }

    record Retired(ReleaseSignature signature, Optional<BundleId> replacement, Instant retiredAt)
        implements PartnerBundleSyncState {
        public Retired {
            Objects.requireNonNull(signature, "signature required");
            Objects.requireNonNull(replacement, "replacement required");
            Objects.requireNonNull(retiredAt, "retiredAt required");
        }
    }
}
