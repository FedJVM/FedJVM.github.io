// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public record MatchOutcome(List<Placement> placements) {
    private static final Comparator<EntityPhysicsState> STANDING_ORDER = Comparator
        .comparing(EntityPhysicsState::isAlive).reversed()
        .thenComparing(Comparator.comparingInt(EntityPhysicsState::eliminations).reversed())
        .thenComparing(Comparator.comparingInt(EntityPhysicsState::healthPoints).reversed())
        .thenComparing(entity -> entity.playerId().value());

    public MatchOutcome {
        placements = List.copyOf(placements);
    }

    public static MatchOutcome rank(Collection<EntityPhysicsState> finalEntities) {
        List<EntityPhysicsState> ordered = finalEntities.stream().sorted(STANDING_ORDER).toList();
        List<Placement> placements = new ArrayList<>();
        for (int index = 0; index < ordered.size(); index++) {
            EntityPhysicsState entity = ordered.get(index);
            placements.add(new Placement(
                entity.playerId(), index + Placement.WINNING_RANK, entity.eliminations(), entity.healthPoints(), entity.isAlive()));
        }
        return new MatchOutcome(placements);
    }
}
