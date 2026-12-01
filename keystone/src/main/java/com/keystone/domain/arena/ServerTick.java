// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record ServerTick(long tick) implements Comparable<ServerTick> {
    public static final ServerTick ZERO = new ServerTick(0L);

    public ServerTick {
        Constraints.require(tick >= 0L, RuleId.SERVER_TICK_NON_NEGATIVE, () -> "server tick cannot be negative: " + tick);
    }

    public ServerTick next() {
        return new ServerTick(Math.incrementExact(tick));
    }

    public ServerTick plusTicks(long ticks) {
        return new ServerTick(Math.addExact(tick, ticks));
    }

    public long ticksSince(ServerTick earlierTick) {
        return tick - earlierTick.tick;
    }

    public boolean isBefore(ServerTick otherTick) {
        return tick < otherTick.tick;
    }

    public boolean isAtOrAfter(ServerTick otherTick) {
        return tick >= otherTick.tick;
    }

    @Override
    public int compareTo(ServerTick otherTick) {
        return Long.compare(tick, otherTick.tick);
    }

    @Override
    public String toString() {
        return Long.toString(tick);
    }
}
