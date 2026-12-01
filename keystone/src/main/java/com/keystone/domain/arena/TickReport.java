// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import java.util.List;
import java.util.Objects;

public record TickReport(ServerTick tick, List<IntentResolution> resolutions, List<HitEvent> hits) {
    public TickReport {
        Objects.requireNonNull(tick, "tick required");
        resolutions = List.copyOf(resolutions);
        hits = List.copyOf(hits);
    }

    public static TickReport quiet(ServerTick tick) {
        return new TickReport(tick, List.of(), List.of());
    }
}
