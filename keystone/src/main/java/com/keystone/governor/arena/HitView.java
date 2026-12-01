// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.arena.HitEvent;

public record HitView(String attackerId, String targetId, int damagePoints, boolean isElimination) {
    public static HitView of(HitEvent hit) {
        return new HitView(hit.attacker().value(), hit.target().value(), hit.damagePoints(), hit.isElimination());
    }
}
