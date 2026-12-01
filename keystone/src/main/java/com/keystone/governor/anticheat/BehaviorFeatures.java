// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.anticheat;

import com.keystone.domain.anticheat.Embedding;
import com.keystone.storage.TelemetryWindowStats;

record BehaviorFeatures(float aimSnapRatio, float roboticRegularity, float cadenceSaturation, float speedRatio) {
    private static final double MAX_AIM_SNAP_DEGREES = 180.0;
    private static final int MIN_SAMPLES_FOR_REGULARITY = 3;
    private static final double ROBOTIC_INTERVAL_STD_DEV_MS = 0.05;
    private static final float ROBOTIC_REGULARITY_SCORE = 0.99f;
    private static final float HUMAN_REGULARITY_SCORE = 0.15f;
    private static final float AIM_SNAP_SATURATION_THRESHOLD = 0.85f;
    private static final float SATURATED_CADENCE_SCORE = 0.92f;
    private static final float NORMAL_CADENCE_SCORE = 0.20f;
    private static final float FEATURES_IN_INTENSITY = 3.0f;

    static BehaviorFeatures extractFrom(TelemetryWindowStats stats) {
        float aimSnapRatio = (float) Math.min(1.0, stats.maxAimAngleDeltaDegrees() / MAX_AIM_SNAP_DEGREES);
        boolean hasRoboticTiming = stats.sampleCount() >= MIN_SAMPLES_FOR_REGULARITY
            && stats.stdDevInputIntervalMs() < ROBOTIC_INTERVAL_STD_DEV_MS;
        return new BehaviorFeatures(
            aimSnapRatio,
            hasRoboticTiming ? ROBOTIC_REGULARITY_SCORE : HUMAN_REGULARITY_SCORE,
            aimSnapRatio > AIM_SNAP_SATURATION_THRESHOLD ? SATURATED_CADENCE_SCORE : NORMAL_CADENCE_SCORE,
            (float) Math.clamp(stats.maxSpeedRatio(), 0.0, 1.0));
    }

    Embedding toEmbedding() {
        return Embedding.of(aimSnapRatio, roboticRegularity, cadenceSaturation, speedRatio);
    }

    float intensity() {
        return (aimSnapRatio + roboticRegularity + speedRatio) / FEATURES_IN_INTENSITY;
    }
}
