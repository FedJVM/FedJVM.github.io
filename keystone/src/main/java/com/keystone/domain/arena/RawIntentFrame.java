// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

public record RawIntentFrame(
    Long clientViewTick,
    Float dx,
    Float dy,
    Float dz,
    Float aimYawDegrees,
    Float aimPitchDegrees,
    Boolean firesWeapon,
    String targetPlayerId,
    Float rayDirectionX,
    Float rayDirectionY,
    Float rayDirectionZ
) {}
