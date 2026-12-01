// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.arena.EntityPhysicsState;

public record OpponentView(
    String playerId,
    float x, float y, float z,
    float aimYawDegrees,
    float aimPitchDegrees,
    int healthPoints
) {
    public static OpponentView of(EntityPhysicsState entity) {
        return new OpponentView(
            entity.playerId().value(),
            entity.position().x(), entity.position().y(), entity.position().z(),
            entity.aim().yawDegrees(), entity.aim().pitchDegrees(),
            entity.healthPoints());
    }
}
