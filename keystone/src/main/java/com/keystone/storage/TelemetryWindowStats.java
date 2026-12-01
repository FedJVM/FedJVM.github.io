// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

public record TelemetryWindowStats(
    int sampleCount,
    double meanInputIntervalMs,
    double stdDevInputIntervalMs,
    double maxAimAngleDeltaDegrees,
    double maxSpeedRatio
) {
    public static final TelemetryWindowStats EMPTY = new TelemetryWindowStats(0, 0.0, Double.MAX_VALUE, 0.0, 0.0);
}
