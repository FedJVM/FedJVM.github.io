// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.rules;

import static com.keystone.domain.rules.ConstraintLevel.AGGREGATE;
import static com.keystone.domain.rules.ConstraintLevel.AUTHORIZATION;
import static com.keystone.domain.rules.ConstraintLevel.FIELD;
import static com.keystone.domain.rules.ConstraintLevel.LIFECYCLE;

public enum RuleId {
    REQUIRED_FIELD(FIELD, "A required value is missing"),
    IDENTIFIER_FORMAT(FIELD, "Identifiers are 1-96 safe characters"),
    FINITE_NUMBER(FIELD, "Numeric values must be finite"),
    ENCODING_FORMAT(FIELD, "Encoded payloads must decode cleanly"),
    MOVEMENT_SPEED_LIMIT(FIELD, "Movement per tick must not exceed the ruleset speed limit"),
    AIM_ANGLE_RANGE(FIELD, "Aim pitch must be within [-90, 90] degrees"),
    SERVER_TICK_NON_NEGATIVE(FIELD, "Server ticks are never negative"),
    HITBOX_EXTENT_RANGE(FIELD, "Hitbox half-extents must be positive and bounded"),
    RAY_DIRECTION_NON_ZERO(FIELD, "A shot direction must be a non-zero vector"),
    RAY_DISTANCE_RANGE(FIELD, "A shot range must be positive and bounded"),
    LEDGER_NON_NEGATIVE(FIELD, "Currency amounts are never negative"),
    ITEM_QUANTITY_NON_NEGATIVE(FIELD, "Item quantities are never negative"),
    SRI_FORMAT(FIELD, "Subresource integrity hashes are sha384- followed by 64 Base64 characters"),
    SEMVER_FORMAT(FIELD, "Versions are MAJOR.MINOR.PATCH with non-negative integers"),
    PARTNER_ORIGIN_FORMAT(FIELD, "Partner origins are https hosts without wildcard, path, query or credentials"),
    EXTERNAL_URI_SAFETY(FIELD, "External URIs must be https and must not reach private or internal hosts"),
    CSS_VARIABLE_FORMAT(FIELD, "CSS variables are --kebab-case names with plain values"),
    DISPLAY_NAME_FORMAT(FIELD, "Names are 3-64 printable characters"),
    PASSWORD_STRENGTH(FIELD, "Passwords are at least 10 characters"),
    REGION_FORMAT(FIELD, "Regions are lowercase cloud-region codes"),
    SKILL_RATING_RANGE(FIELD, "Skill rating must be within the platform MMR range"),
    WEIGHT_RANGE(FIELD, "Collusion weights are within [0, 1]"),
    SCORE_RANGE(FIELD, "Scores and thresholds are within [0, 1]"),
    EMBEDDING_DIMENSION(FIELD, "Behavior embeddings have a fixed dimension"),
    RULESET_LIMIT_RANGE(FIELD, "Ruleset limits must be positive and within platform ceilings"),
    RULE_MODIFIER_RANGE(FIELD, "Partner rule modifiers must be within platform bounds"),
    QUOTA_RANGE(FIELD, "Byte quotas must be positive and within the lightweight ceiling"),
    ASSET_SIZE_POSITIVE(FIELD, "Assets must contain at least one byte"),

    ACTOR_ELIMINATED(AGGREGATE, "Eliminated players cannot act"),
    WEAPON_COOLDOWN(AGGREGATE, "A weapon cannot fire before its cooldown tick"),
    AMMO_AVAILABLE(AGGREGATE, "A weapon cannot fire with an empty magazine or while reloading"),
    REWIND_WINDOW(AGGREGATE, "Shots must reference a tick inside the lag-compensation window"),
    SHOT_GEOMETRY(AGGREGATE, "A claimed hit must match the server's raycast against historical hitboxes"),
    SHOT_OCCLUDED(AGGREGATE, "A claimed hit must not pass through level geometry"),
    INPUT_BUFFER_OVERFLOW(AGGREGATE, "A player may not queue more intents than the input buffer holds"),
    ROSTER_MEMBERSHIP(AGGREGATE, "Only rostered players may act in a match"),
    ROSTER_SIZE(AGGREGATE, "A roster must stay within the ruleset's player bounds"),
    LITE_SUBSET(AGGREGATE, "Lightweight assets must be a subset of full assets"),
    DEPENDENCY_COMPLETE(AGGREGATE, "Every asset set must include all dependencies of its members"),
    LITE_BUDGET(AGGREGATE, "Lightweight assets must fit the lightweight byte budget"),
    RELEASE_VERSION_MONOTONIC(AGGREGATE, "A new release must have a greater version than every previous release"),
    PROTECTED_SLOT(AGGREGATE, "Partners cannot override authoritative asset slots"),
    OVERLAY_QUOTA(AGGREGATE, "A partner overlay must fit its byte quota"),
    RULESET_CONSISTENCY(AGGREGATE, "Ruleset limits must be mutually consistent"),
    REWARD_CONSERVATION(AGGREGATE, "Minted rewards must equal what the ruleset grants for the recorded outcome"),
    VERDICT_CONSISTENCY(AGGREGATE, "A verdict must agree with its score and thresholds"),
    TRADE_FUNDS(AGGREGATE, "A trade party must own what it offers"),
    TRADE_PARTIES_DISTINCT(AGGREGATE, "A trade needs two different players and a non-empty exchange"),
    ROLLOUT_TARGETS(AGGREGATE, "A selective rollout must name active partners"),
    RESOURCE_UNIQUE(AGGREGATE, "A resource with this identity already exists"),

    MATCH_STATE(LIFECYCLE, "The match is not in a state that allows this transition"),
    RELEASE_STATE(LIFECYCLE, "The release is not in a state that allows this transition"),
    RULESET_STATE(LIFECYCLE, "The ruleset is not in a state that allows this transition"),
    PARTNER_STATE(LIFECYCLE, "The partner is not in a state that allows this transition"),
    TRADE_STATE(LIFECYCLE, "The trade is not in a state that allows this transition"),
    ESCROW_STATE(LIFECYCLE, "The inventory is locked in escrow"),
    VERDICT_STATE(LIFECYCLE, "The verdict is not in a state that allows this transition"),
    PLAYER_STANDING(LIFECYCLE, "The player's standing does not allow this action"),
    TICKET_STATE(LIFECYCLE, "The matchmaking ticket is not in a state that allows this transition"),
    CLIENT_VERSION_RETIRED(LIFECYCLE, "The client version is retired; hot-swap to the latest release"),
    CLIENT_VERSION_UNAVAILABLE(LIFECYCLE, "The client version is not live for this origin"),
    MATCH_SETTLED_ONCE(LIFECYCLE, "A match's rewards are settled exactly once"),

    CAPABILITY_MISSING(AUTHORIZATION, "This action requires credentials"),
    CREDENTIAL_INVALID(AUTHORIZATION, "The presented credentials are not valid"),
    SESSION_EXPIRED(AUTHORIZATION, "The session has expired"),
    CAPABILITY_SCOPE(AUTHORIZATION, "The credentials do not cover this resource"),
    ORIGIN_MISMATCH(AUTHORIZATION, "The request origin does not match the session's bound origin"),
    DOWNLOAD_LINK_INVALID(AUTHORIZATION, "The download link signature is invalid or expired");

    private final ConstraintLevel level;
    private final String description;

    RuleId(ConstraintLevel level, String description) {
        this.level = level;
        this.description = description;
    }

    public ConstraintLevel level() {
        return level;
    }

    public String description() {
        return description;
    }
}
