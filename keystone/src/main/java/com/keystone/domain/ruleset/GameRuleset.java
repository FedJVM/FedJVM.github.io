// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

import com.keystone.domain.identity.BundleId;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.RulesetId;
import com.keystone.domain.mutation.DescribesState;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.time.Instant;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public sealed interface GameRuleset extends DescribesState
    permits GameRuleset.Draft, GameRuleset.Approved, GameRuleset.Bound {

    RulesetId rulesetId();

    GameId gameId();

    int version();

    RulesetLimits limits();

    static Draft draft(RulesetId rulesetId, GameId gameId, int version, RulesetLimits limits, Instant at) {
        return new Draft(rulesetId, gameId, version, limits, at);
    }

    static Approved requireApproved(GameRuleset ruleset) {
        return switch (ruleset) {
            case Approved approved -> approved;
            case Bound bound -> new Approved(bound.rulesetId(), bound.gameId(), bound.version(), bound.limits(), bound.boundAt());
            case Draft draft -> throw new ConstraintViolation(RuleId.RULESET_STATE,
                "ruleset " + draft.rulesetId() + " is still a draft");
        };
    }

    static Bound bindToRelease(GameRuleset ruleset, BundleId bundleId, Instant at) {
        return switch (ruleset) {
            case Approved approved -> approved.bindTo(bundleId, at);
            case Bound bound -> bound.alsoBindTo(bundleId);
            case Draft draft -> throw new ConstraintViolation(RuleId.RULESET_STATE,
                "ruleset " + draft.rulesetId() + " must be approved before it is bound to a release");
        };
    }

    @Override
    default String describeState() {
        return getClass().getSimpleName() + "@v" + version();
    }

    record Draft(RulesetId rulesetId, GameId gameId, int version, RulesetLimits limits, Instant draftedAt)
        implements GameRuleset {
        public Draft {
            Objects.requireNonNull(rulesetId, "rulesetId required");
            Objects.requireNonNull(gameId, "gameId required");
            Objects.requireNonNull(limits, "limits required");
            Objects.requireNonNull(draftedAt, "draftedAt required");
        }

        public Approved approve(Instant at) {
            return new Approved(rulesetId, gameId, version, limits, at);
        }
    }

    record Approved(RulesetId rulesetId, GameId gameId, int version, RulesetLimits limits, Instant approvedAt)
        implements GameRuleset {
        public Approved {
            Objects.requireNonNull(rulesetId, "rulesetId required");
            Objects.requireNonNull(limits, "limits required");
        }

        public Bound bindTo(BundleId bundleId, Instant at) {
            return new Bound(rulesetId, gameId, version, limits, Set.of(bundleId), at);
        }
    }

    record Bound(RulesetId rulesetId, GameId gameId, int version, RulesetLimits limits, Set<BundleId> boundReleases, Instant boundAt)
        implements GameRuleset {
        public Bound {
            Objects.requireNonNull(rulesetId, "rulesetId required");
            Objects.requireNonNull(limits, "limits required");
            boundReleases = Set.copyOf(boundReleases);
        }

        public Bound alsoBindTo(BundleId bundleId) {
            Set<BundleId> releases = new HashSet<>(boundReleases);
            releases.add(bundleId);
            return new Bound(rulesetId, gameId, version, limits, releases, boundAt);
        }
    }
}
