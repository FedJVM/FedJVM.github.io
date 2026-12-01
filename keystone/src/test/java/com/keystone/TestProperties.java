// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone;

public final class TestProperties {
    public static final String OPERATOR_KEY = "test-operator-key-0123456789abcdef";
    public static final String DETERMINISTIC_CLOCK = "keystone.simulation.clock-autostart=false";
    public static final String RECORDING_WEBHOOKS = "keystone.webhooks.transport=recording";
    public static final String FAST_WEBHOOK_RETRY = "keystone.webhooks.initial-backoff=10ms";
    public static final String TEST_OPERATOR = "keystone.security.operator-keys.test-ops=" + OPERATOR_KEY;
    public static final String TEST_SECRET = "keystone.security.signing-secret=test-signing-secret-0123456789abcdef";

    private TestProperties() {}
}
