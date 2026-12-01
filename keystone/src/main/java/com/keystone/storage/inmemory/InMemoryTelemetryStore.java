// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage.inmemory;

import com.keystone.domain.anticheat.InputTelemetryResource;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.rules.RejectionFact;
import com.keystone.storage.TelemetryStore;
import com.keystone.storage.TelemetryWindowStats;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@InMemoryInfrastructure
public class InMemoryTelemetryStore implements TelemetryStore {
    private static final int STATS_WINDOW_ROWS = 128;
    private static final int RETAINED_ROWS_PER_KEY = 1_024;

    private record SeriesKey(MatchId matchId, PlayerId playerId) {}

    private final Map<SeriesKey, List<InputTelemetryResource>> samplesByKey = new ConcurrentHashMap<>();
    private final Map<SeriesKey, List<RejectionFact>> rejectionsByKey = new ConcurrentHashMap<>();

    @Override
    public void append(List<InputTelemetryResource> samples) {
        for (InputTelemetryResource sample : samples) {
            List<InputTelemetryResource> series = samplesByKey.computeIfAbsent(
                new SeriesKey(sample.matchId(), sample.playerId()), key -> new CopyOnWriteArrayList<>());
            series.add(sample);
            if (series.size() > RETAINED_ROWS_PER_KEY) {
                series.removeFirst();
            }
        }
    }

    @Override
    public TelemetryWindowStats windowStats(MatchId matchId, PlayerId playerId) {
        List<InputTelemetryResource> series = samplesByKey.getOrDefault(new SeriesKey(matchId, playerId), List.of());
        List<InputTelemetryResource> window = List.copyOf(series.subList(Math.max(0, series.size() - STATS_WINDOW_ROWS), series.size()));
        if (window.isEmpty()) {
            return TelemetryWindowStats.EMPTY;
        }
        double meanIntervalMs = window.stream().mapToDouble(InputTelemetryResource::inputIntervalMs).average().orElse(0.0);
        double variance = window.stream()
            .mapToDouble(sample -> Math.pow(sample.inputIntervalMs() - meanIntervalMs, 2))
            .average()
            .orElse(0.0);
        return new TelemetryWindowStats(
            window.size(),
            meanIntervalMs,
            Math.sqrt(variance),
            window.stream().mapToDouble(sample -> Math.abs(sample.aimAngleDeltaDegrees())).max().orElse(0.0),
            window.stream().mapToDouble(InputTelemetryResource::speedRatio).max().orElse(0.0));
    }

    @Override
    public int recordRejection(MatchId matchId, PlayerId playerId, RejectionFact fact) {
        List<RejectionFact> facts = rejectionsByKey.computeIfAbsent(new SeriesKey(matchId, playerId), key -> new CopyOnWriteArrayList<>());
        facts.add(fact);
        return facts.size();
    }

    @Override
    public List<RejectionFact> findRejections(MatchId matchId, PlayerId playerId) {
        return List.copyOf(rejectionsByKey.getOrDefault(new SeriesKey(matchId, playerId), List.of()));
    }
}
