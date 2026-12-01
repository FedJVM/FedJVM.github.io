// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.arena.EntityPhysicsState;

public record SelfView(
    String playerId,
    float x, float y, float z,
    float velocityX, float velocityY, float velocityZ,
    float aimYawDegrees,
    float aimPitchDegrees,
    int healthPoints,
    int ammoInMagazine,
    long nextAllowedFireTick,
    long reloadReadyTick,
    int eliminations
) {
    public static SelfView of(EntityPhysicsState entity) {
        return new SelfView(
            entity.playerId().value(),
            entity.position().x(), entity.position().y(), entity.position().z(),
            entity.velocityUnitsPerMs().x(), entity.velocityUnitsPerMs().y(), entity.velocityUnitsPerMs().z(),
            entity.aim().yawDegrees(), entity.aim().pitchDegrees(),
            entity.healthPoints(),
            entity.ammoInMagazine(),
            entity.nextAllowedFireTick().tick(),
            entity.reloadReadyTick().tick(),
            entity.eliminations());
    }
}
