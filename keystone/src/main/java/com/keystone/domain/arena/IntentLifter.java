// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.ruleset.MatchRules;

import java.time.Instant;
import java.util.Optional;

import static com.keystone.domain.rules.Constraints.requirePresent;

public final class IntentLifter {
    private IntentLifter() {}

    public static ValidatedPlayerIntent lift(
        RawIntentFrame frame,
        PlayerCapability capability,
        MatchRules rules,
        Instant receivedAt
    ) {
        requirePresent(frame, "frame");
        ServerTick clientViewTick = new ServerTick(requirePresent(frame.clientViewTick(), "clientViewTick"));
        Vector3 displacement = new Vector3(
            requirePresent(frame.dx(), "dx"), requirePresent(frame.dy(), "dy"), requirePresent(frame.dz(), "dz"));
        Aim aim = new Aim(
            requirePresent(frame.aimYawDegrees(), "aimYawDegrees"), requirePresent(frame.aimPitchDegrees(), "aimPitchDegrees"));
        return new ValidatedPlayerIntent(
            capability.playerId(),
            capability.sessionId(),
            clientViewTick,
            new MovementDelta(displacement, rules.movementBudget()),
            aim,
            liftShot(frame),
            receivedAt);
    }

    private static Optional<ShotIntent> liftShot(RawIntentFrame frame) {
        if (!Boolean.TRUE.equals(frame.firesWeapon())) {
            return Optional.empty();
        }
        Vector3 direction = new Vector3(
            requirePresent(frame.rayDirectionX(), "rayDirectionX"),
            requirePresent(frame.rayDirectionY(), "rayDirectionY"),
            requirePresent(frame.rayDirectionZ(), "rayDirectionZ"));
        Optional<PlayerId> claimedTarget = Optional.ofNullable(frame.targetPlayerId()).map(PlayerId::of);
        return Optional.of(new ShotIntent(direction, claimedTarget));
    }
}
