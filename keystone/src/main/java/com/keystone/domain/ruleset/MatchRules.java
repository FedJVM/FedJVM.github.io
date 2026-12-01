// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.ruleset;

import com.keystone.domain.arena.MovementBudget;
import com.keystone.domain.federation.RuleModifiers;
import com.keystone.domain.identity.RulesetId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Objects;
import java.util.Optional;

public record MatchRules(RulesetId rulesetId, RulesetLimits limits, float gravityMultiplier, int matchDurationSeconds) {
    public MatchRules {
        Objects.requireNonNull(rulesetId, "rulesetId required");
        Objects.requireNonNull(limits, "limits required");
        float requestedGravity = gravityMultiplier;
        int requestedDuration = matchDurationSeconds;
        Constraints.require(limits.partnerBounds().allowsGravity(requestedGravity), RuleId.RULE_MODIFIER_RANGE,
            () -> "gravity multiplier " + requestedGravity + " is outside the ruleset's partner bounds");
        Constraints.require(limits.partnerBounds().allowsMatchDuration(requestedDuration), RuleId.RULE_MODIFIER_RANGE,
            () -> "match duration " + requestedDuration + "s is outside the ruleset's partner bounds");
    }

    public static MatchRules from(RulesetId rulesetId, RulesetLimits limits, Optional<RuleModifiers> hostModifiers) {
        PartnerTweakBounds bounds = limits.partnerBounds();
        float gravity = hostModifiers.map(modifiers -> bounds.clampGravity(modifiers.gravityMultiplier())).orElse(1.0f);
        int duration = hostModifiers
            .map(modifiers -> bounds.clampMatchDuration(modifiers.matchDurationSeconds()))
            .orElse(limits.format().defaultDurationSeconds());
        return new MatchRules(rulesetId, limits, gravity, duration);
    }

    public MovementBudget movementBudget() {
        return new MovementBudget(limits.maxUnitsPerTick());
    }

    public float fallUnitsPerTick() {
        return limits.movement().fallUnitsPerTick() * gravityMultiplier;
    }

    public long durationTicks() {
        return limits.timing().ticksIn(matchDurationSeconds);
    }
}
