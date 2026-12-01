// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.identity.PlayerId;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public record HitboxHistory(Map<ServerTick, Map<PlayerId, BoundingHitbox>> snapshots, int retainedTicks) {
    public HitboxHistory {
        snapshots = Map.copyOf(snapshots);
        if (retainedTicks < 0) {
            throw new IllegalArgumentException("retainedTicks must be non-negative");
        }
    }

    public static HitboxHistory empty(int retainedTicks) {
        return new HitboxHistory(Map.of(), retainedTicks);
    }

    public HitboxHistory record(ServerTick tick, Map<PlayerId, BoundingHitbox> hitboxes) {
        TreeMap<ServerTick, Map<PlayerId, BoundingHitbox>> retained = new TreeMap<>(snapshots);
        retained.put(tick, Map.copyOf(hitboxes));
        retained.headMap(new ServerTick(Math.max(0L, tick.tick() - retainedTicks))).clear();
        return new HitboxHistory(retained, retainedTicks);
    }

    public Optional<Map<PlayerId, BoundingHitbox>> at(ServerTick tick) {
        return Optional.ofNullable(snapshots.get(tick));
    }
}
