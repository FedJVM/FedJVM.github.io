// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.identity.MatchId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

final class MatchClock {
    private static final Logger log = LoggerFactory.getLogger(MatchClock.class);

    private final Map<MatchId, Thread> clockThreads = new ConcurrentHashMap<>();

    void start(MatchId matchId, Duration tickInterval, BooleanSupplier advanceOneTick) {
        Thread clockThread = Thread.ofVirtual()
            .name("arena-clock-" + matchId.value())
            .unstarted(() -> runUntilStopped(matchId, tickInterval, advanceOneTick));
        clockThreads.put(matchId, clockThread);
        clockThread.start();
    }

    void stop(MatchId matchId) {
        Thread clockThread = clockThreads.remove(matchId);
        if (clockThread != null && clockThread != Thread.currentThread()) {
            clockThread.interrupt();
        }
    }

    void stopAll() {
        clockThreads.keySet().forEach(this::stop);
    }

    private void runUntilStopped(MatchId matchId, Duration tickInterval, BooleanSupplier advanceOneTick) {
        long intervalNanos = tickInterval.toNanos();
        long nextDeadline = System.nanoTime();
        try {
            while (!Thread.currentThread().isInterrupted()) {
                nextDeadline += intervalNanos;
                if (!advanceOneTick.getAsBoolean()) {
                    return;
                }
                long remainingNanos = nextDeadline - System.nanoTime();
                if (remainingNanos > 0) {
                    Thread.sleep(Duration.ofNanos(remainingNanos));
                } else {
                    nextDeadline = System.nanoTime();
                }
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException tickFailure) {
            log.error("Tick clock for match {} stopped after a failure", matchId, tickFailure);
        } finally {
            clockThreads.remove(matchId, Thread.currentThread());
        }
    }
}
