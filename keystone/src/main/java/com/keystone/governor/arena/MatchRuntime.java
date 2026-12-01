// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.anticheat.InputTelemetryResource;
import com.keystone.domain.arena.ValidatedPlayerIntent;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class MatchRuntime {
    private static final float NANOS_PER_MILLISECOND = 1_000_000f;

    private final int inputBufferCapacity;
    private final int telemetryFlushTicks;
    private final Map<PlayerId, ArrayDeque<QueuedIntent>> queuesByPlayer = new HashMap<>();
    private final Map<PlayerId, Instant> lastReceivedAtByPlayer = new HashMap<>();
    private final List<InputTelemetryResource> pendingTelemetry = new ArrayList<>();
    private int ticksSinceTelemetryFlush;

    MatchRuntime(int inputBufferCapacity, int telemetryFlushTicks) {
        this.inputBufferCapacity = inputBufferCapacity;
        this.telemetryFlushTicks = telemetryFlushTicks;
    }

    synchronized int enqueue(ValidatedPlayerIntent intent) {
        ArrayDeque<QueuedIntent> queue = queuesByPlayer.computeIfAbsent(intent.playerId(), player -> new ArrayDeque<>());
        Constraints.require(queue.size() < inputBufferCapacity, RuleId.INPUT_BUFFER_OVERFLOW,
            () -> "input buffer holds at most " + inputBufferCapacity + " intents; wait for the server tick");
        Instant previous = lastReceivedAtByPlayer.put(intent.playerId(), intent.receivedAt());
        float intervalMs = previous == null ? 0f : Duration.between(previous, intent.receivedAt()).toNanos() / NANOS_PER_MILLISECOND;
        queue.addLast(new QueuedIntent(intent, intervalMs));
        return queue.size();
    }

    synchronized List<QueuedIntent> drainOnePerPlayer() {
        List<QueuedIntent> drained = new ArrayList<>();
        for (ArrayDeque<QueuedIntent> queue : queuesByPlayer.values()) {
            QueuedIntent next = queue.pollFirst();
            if (next != null) {
                drained.add(next);
            }
        }
        return drained;
    }

    synchronized Optional<List<InputTelemetryResource>> collectTelemetry(List<InputTelemetryResource> samples) {
        pendingTelemetry.addAll(samples);
        ticksSinceTelemetryFlush++;
        if (ticksSinceTelemetryFlush < telemetryFlushTicks) {
            return Optional.empty();
        }
        return Optional.of(drainTelemetry());
    }

    synchronized List<InputTelemetryResource> drainTelemetry() {
        List<InputTelemetryResource> batch = List.copyOf(pendingTelemetry);
        pendingTelemetry.clear();
        ticksSinceTelemetryFlush = 0;
        return batch;
    }
}
