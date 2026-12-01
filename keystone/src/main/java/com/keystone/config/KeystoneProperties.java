// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.config;

import com.keystone.domain.ruleset.MovementRules;
import com.keystone.domain.ruleset.TimingRules;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@ConfigurationProperties(prefix = "keystone")
public record KeystoneProperties(
    @DefaultValue Infra infra,
    @DefaultValue Simulation simulation,
    @DefaultValue AntiCheat anticheat,
    @DefaultValue Federation federation,
    Security security,
    @DefaultValue Assets assets,
    @DefaultValue Webhooks webhooks,
    @DefaultValue Matchmaking matchmaking,
    @DefaultValue Economy economy,
    @DefaultValue Site site
) {
    public KeystoneProperties {
        Objects.requireNonNull(security, "keystone.security must be configured");
    }

    public record Infra(@DefaultValue("in-memory") InfraMode mode) {
        public Infra {
            if (mode == InfraMode.EXTERNAL) {
                throw new IllegalArgumentException(
                    "keystone.infra.mode=external is not available yet: no external storage adapters are bundled. "
                        + "Use in-memory, or add adapters that implement the storage ports.");
            }
        }
    }

    public record Simulation(
        @DefaultValue("64") int tickRateHz,
        @DefaultValue("1.25") float maxUnitsPerMs,
        @DefaultValue("16") int maxRewindTicks,
        @DefaultValue("true") boolean clockAutostart,
        @DefaultValue("8") int inputBufferCapacity,
        @DefaultValue("16") int telemetryFlushTicks
    ) {
        public Simulation {
            new TimingRules(tickRateHz, maxRewindTicks);
            new MovementRules(maxUnitsPerMs, 0f);
            requireRange(inputBufferCapacity, 1, 256, "keystone.simulation.input-buffer-capacity");
            requireRange(telemetryFlushTicks, 1, 1_024, "keystone.simulation.telemetry-flush-ticks");
        }
    }

    public record AntiCheat(
        @DefaultValue("0.55") float watchThreshold,
        @DefaultValue("0.80") float anomalyThreshold,
        @DefaultValue("5") int rejectionsBeforeQuarantine,
        @DefaultValue("0.40") float collusionWeightPerIncident,
        @DefaultValue("0.75") float maxCollusionWeight
    ) {
        public AntiCheat {
            requireUnit(watchThreshold, "keystone.anticheat.watch-threshold");
            requireUnit(anomalyThreshold, "keystone.anticheat.anomaly-threshold");
            if (watchThreshold >= anomalyThreshold) {
                throw new IllegalArgumentException("keystone.anticheat.watch-threshold must be below anomaly-threshold");
            }
            requireRange(rejectionsBeforeQuarantine, 1, 1_000, "keystone.anticheat.rejections-before-quarantine");
            requireUnit(collusionWeightPerIncident, "keystone.anticheat.collusion-weight-per-incident");
            requireUnit(maxCollusionWeight, "keystone.anticheat.max-collusion-weight");
        }
    }

    public record Federation(
        @DefaultValue("2097152") long maxLightweightBundleBytes,
        @DefaultValue("0.15") double partnerRoyaltyRate,
        @DefaultValue("15m") Duration embedSessionTtl
    ) {
        public Federation {
            requireRange(maxLightweightBundleBytes, 1, 2L * 1024L * 1024L, "keystone.federation.max-lightweight-bundle-bytes");
            requireUnit(partnerRoyaltyRate, "keystone.federation.partner-royalty-rate");
            requirePositive(embedSessionTtl, "keystone.federation.embed-session-ttl");
        }
    }

    public record Security(
        String signingSecret,
        @DefaultValue("2h") Duration playerSessionTtl,
        @DefaultValue List<String> portalOrigins,
        @DefaultValue Map<String, String> operatorKeys
    ) {
        public static final int MIN_SECRET_LENGTH = 32;
        public static final int MIN_OPERATOR_KEY_LENGTH = 24;

        public Security {
            if (signingSecret == null || signingSecret.length() < MIN_SECRET_LENGTH) {
                throw new IllegalArgumentException(
                    "keystone.security.signing-secret must be at least " + MIN_SECRET_LENGTH + " characters");
            }
            requirePositive(playerSessionTtl, "keystone.security.player-session-ttl");
            portalOrigins = List.copyOf(portalOrigins);
            operatorKeys = Map.copyOf(operatorKeys);
            operatorKeys.forEach((operatorId, key) -> {
                if (key == null || key.length() < MIN_OPERATOR_KEY_LENGTH) {
                    throw new IllegalArgumentException("operator key for " + operatorId
                        + " must be at least " + MIN_OPERATOR_KEY_LENGTH + " characters");
                }
            });
        }

        @Override
        public String toString() {
            return "Security[signingSecret=REDACTED, playerSessionTtl=" + playerSessionTtl
                + ", portalOrigins=" + portalOrigins + ", operators=" + operatorKeys.keySet() + "]";
        }
    }

    public record Assets(
        @DefaultValue("http://localhost:8080") URI publicBaseUrl,
        @DefaultValue("30m") Duration downloadLinkTtl
    ) {
        public Assets {
            requirePositive(downloadLinkTtl, "keystone.assets.download-link-ttl");
        }
    }

    public record Webhooks(
        @DefaultValue("http") WebhookTransportKind transport,
        @DefaultValue("3") int maxAttempts,
        @DefaultValue("500ms") Duration initialBackoff,
        @DefaultValue("5s") Duration requestTimeout
    ) {
        public Webhooks {
            requireRange(maxAttempts, 1, 10, "keystone.webhooks.max-attempts");
            requirePositive(initialBackoff, "keystone.webhooks.initial-backoff");
            requirePositive(requestTimeout, "keystone.webhooks.request-timeout");
        }
    }

    public record Matchmaking(
        @DefaultValue("150") int baseMmrWindow,
        @DefaultValue("25") int mmrWindowGrowthPerSecond
    ) {
        public Matchmaking {
            requireRange(baseMmrWindow, 0, 5_000, "keystone.matchmaking.base-mmr-window");
            requireRange(mmrWindowGrowthPerSecond, 0, 5_000, "keystone.matchmaking.mmr-window-growth-per-second");
        }
    }

    public record Economy(
        @DefaultValue("100") long startingBalance,
        @DefaultValue("starter-blaster") String starterItem
    ) {
        public Economy {
            requireRange(startingBalance, 0, 1_000_000, "keystone.economy.starting-balance");
        }
    }

    public record Site(
        @DefaultValue({"https://FedJVM.github.io", "http://localhost:[*]", "http://127.0.0.1:[*]"}) List<String> allowedOrigins
    ) {
        private static final String ANY_ORIGIN = "*";

        public Site {
            allowedOrigins = allowedOrigins.stream().map(Site::normalizeOrigin).toList();
            allowedOrigins.forEach(Site::requireWebOrigin);
        }

        private static String normalizeOrigin(String origin) {
            return origin.strip().toLowerCase(Locale.ROOT);
        }

        private static void requireWebOrigin(String origin) {
            boolean isWebOrigin = origin.startsWith("https://") || origin.startsWith("http://");
            if (origin.isBlank() || origin.equals(ANY_ORIGIN) || !isWebOrigin) {
                throw new IllegalArgumentException(
                    "keystone.site.allowed-origins entries must be http(s) origins or origin patterns, not '" + origin + "'");
            }
        }
    }

    private static void requireRange(long value, long minimum, long maximum, String propertyName) {
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException("%s must be within [%d, %d] but was %d".formatted(propertyName, minimum, maximum, value));
        }
    }

    private static void requireUnit(double value, String propertyName) {
        if (!(value >= 0.0 && value <= 1.0)) {
            throw new IllegalArgumentException(propertyName + " must be within [0, 1] but was " + value);
        }
    }

    private static void requirePositive(Duration duration, String propertyName) {
        if (duration == null || duration.isNegative() || duration.isZero()) {
            throw new IllegalArgumentException(propertyName + " must be a positive duration");
        }
    }
}
