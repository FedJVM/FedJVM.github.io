// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import com.keystone.domain.identity.BundleId;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.RulesetId;
import com.keystone.domain.mutation.DescribesState;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record GameBundleResource(
    BundleId bundleId,
    GameId gameId,
    SemVer version,
    GameBundleManifest manifest,
    RulesetId rulesetId,
    PartnerBundleSyncState syncState,
    Instant stagedAt
) implements DescribesState {
    public GameBundleResource {
        Objects.requireNonNull(bundleId, "bundleId required");
        Objects.requireNonNull(gameId, "gameId required");
        Objects.requireNonNull(version, "version required");
        Objects.requireNonNull(manifest, "manifest required");
        Objects.requireNonNull(rulesetId, "rulesetId required");
        Objects.requireNonNull(syncState, "syncState required");
        Objects.requireNonNull(stagedAt, "stagedAt required");
    }

    public static GameBundleResource stage(GameBundleManifest manifest, RulesetId rulesetId, Instant at) {
        return new GameBundleResource(
            manifest.bundleId(), manifest.gameId(), manifest.version(), manifest, rulesetId,
            new PartnerBundleSyncState.Staged(at), at);
    }

    public GameBundleResource sign(ReleaseSignature signature, Instant at) {
        if (syncState instanceof PartnerBundleSyncState.Staged staged) {
            return withState(staged.verifyIntegrityAndSign(signature, at));
        }
        throw illegalTransition("sign");
    }

    public GameBundleResource goLive(Rollout rollout, Instant at) {
        return switch (syncState) {
            case PartnerBundleSyncState.Published published -> withState(published.broadcastDeltaToTenants(rollout, at));
            case PartnerBundleSyncState.FederatedLive live -> withState(live.widenRollout(rollout));
            default -> throw illegalTransition("go live");
        };
    }

    public GameBundleResource retire(Optional<BundleId> replacement, Instant at) {
        if (syncState instanceof PartnerBundleSyncState.FederatedLive live) {
            return withState(live.deprecateVersion(replacement, at));
        }
        throw illegalTransition("retire");
    }

    public boolean isLiveFor(PlayerOrigin origin) {
        if (!(syncState instanceof PartnerBundleSyncState.FederatedLive live)) {
            return false;
        }
        return switch (origin) {
            case PlayerOrigin.DirectPortal portal -> true;
            case PlayerOrigin.PartnerSite partner -> live.rollout().includes(partner.partnerTenantId());
        };
    }

    public boolean isRetired() {
        return syncState instanceof PartnerBundleSyncState.Retired;
    }

    public boolean isDownloadable() {
        return syncState instanceof PartnerBundleSyncState.Published
            || syncState instanceof PartnerBundleSyncState.FederatedLive;
    }

    public Optional<ReleaseSignature> signature() {
        return switch (syncState) {
            case PartnerBundleSyncState.Staged staged -> Optional.empty();
            case PartnerBundleSyncState.Published published -> Optional.of(published.signature());
            case PartnerBundleSyncState.FederatedLive live -> Optional.of(live.signature());
            case PartnerBundleSyncState.Retired retired -> Optional.of(retired.signature());
        };
    }

    public String stageName() {
        return syncState.getClass().getSimpleName();
    }

    @Override
    public String describeState() {
        return stageName() + "@" + version;
    }

    private GameBundleResource withState(PartnerBundleSyncState nextState) {
        return new GameBundleResource(bundleId, gameId, version, manifest, rulesetId, nextState, stagedAt);
    }

    private ConstraintViolation illegalTransition(String transitionName) {
        return new ConstraintViolation(RuleId.RELEASE_STATE,
            "cannot " + transitionName + " release " + bundleId + " in state " + stageName());
    }
}
