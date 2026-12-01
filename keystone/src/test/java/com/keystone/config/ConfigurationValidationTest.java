// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.config;

import com.keystone.domain.rules.ConstraintViolation;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.BindException;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigurationValidationTest {
    private static final String VALID_SECRET = "a-signing-secret-that-is-long-enough!";

    @Test
    void validConfigurationBindsWithDefaults() {
        KeystoneProperties properties = bind(Map.of("keystone.security.signing-secret", VALID_SECRET));
        assertEquals(64, properties.simulation().tickRateHz());
        assertEquals(InfraMode.IN_MEMORY, properties.infra().mode());
        assertTrue(properties.security().toString().contains("REDACTED"));
    }

    @Test
    void invalidConfigurationFailsAtStartup() {
        assertBindingFails(Map.of());
        assertBindingFails(Map.of("keystone.security.signing-secret", "short"));
        assertBindingFails(withSecret("keystone.infra.mode", "external"));
        assertBindingFails(withSecret("keystone.simulation.tick-rate-hz", "500"));
        assertBindingFails(withSecret("keystone.simulation.max-rewind-ticks", "200"));
        assertBindingFails(withSecret("keystone.anticheat.watch-threshold", "0.9"));
        assertBindingFails(withSecret("keystone.federation.max-lightweight-bundle-bytes", "9999999"));
        assertBindingFails(withSecret("keystone.security.operator-keys.ops", "too-short"));
    }

    private static void assertBindingFails(Map<String, String> source) {
        BindException failure = assertThrows(BindException.class, () -> bind(source));
        Throwable rootCause = failure;
        while (rootCause.getCause() != null) {
            rootCause = rootCause.getCause();
        }
        assertTrue(rootCause instanceof IllegalArgumentException || rootCause instanceof ConstraintViolation
            || rootCause instanceof NullPointerException, rootCause.toString());
    }

    private static Map<String, String> withSecret(String key, String value) {
        Map<String, String> source = new HashMap<>();
        source.put("keystone.security.signing-secret", VALID_SECRET);
        source.put(key, value);
        return source;
    }

    private static KeystoneProperties bind(Map<String, String> source) {
        return new Binder(new MapConfigurationPropertySource(source)).bindOrCreate("keystone", KeystoneProperties.class);
    }
}
