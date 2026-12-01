// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record Aim(float yawDegrees, float pitchDegrees) {
    public static final Aim FORWARD = new Aim(0f, 0f);
    private static final float FULL_TURN_DEGREES = 360f;
    private static final float HALF_TURN_DEGREES = 180f;
    private static final float MAX_PITCH_DEGREES = 90f;

    public Aim {
        Constraints.requireFinite(yawDegrees, "aimYawDegrees");
        Constraints.requireFinite(pitchDegrees, "aimPitchDegrees");
        float pitch = pitchDegrees;
        Constraints.require(Math.abs(pitch) <= MAX_PITCH_DEGREES, RuleId.AIM_ANGLE_RANGE,
            () -> "aim pitch " + pitch + " is outside [-90, 90]");
        yawDegrees = normalizeYaw(yawDegrees);
    }

    public float angularDistanceTo(Aim other) {
        float yawDelta = Math.abs(normalizeYaw(other.yawDegrees - yawDegrees));
        return yawDelta + Math.abs(other.pitchDegrees - pitchDegrees);
    }

    private static float normalizeYaw(float yaw) {
        float wrapped = yaw % FULL_TURN_DEGREES;
        if (wrapped > HALF_TURN_DEGREES) {
            return wrapped - FULL_TURN_DEGREES;
        }
        if (wrapped <= -HALF_TURN_DEGREES) {
            return wrapped + FULL_TURN_DEGREES;
        }
        return wrapped;
    }
}
