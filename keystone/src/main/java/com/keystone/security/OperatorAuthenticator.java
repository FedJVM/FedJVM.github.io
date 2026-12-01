// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.security;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.capability.OperatorCapability;
import com.keystone.domain.identity.OperatorId;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class OperatorAuthenticator {
    private final Map<String, String> operatorKeys;

    public OperatorAuthenticator(KeystoneProperties properties) {
        this.operatorKeys = properties.security().operatorKeys();
    }

    public OperatorCapability authenticate(String rawKey) {
        return operatorKeys.entrySet().stream()
            .filter(entry -> CryptographicDigests.isSameSignature(entry.getValue(), rawKey))
            .map(entry -> new OperatorCapability(OperatorId.of(entry.getKey())))
            .findFirst()
            .orElseThrow(() -> new ConstraintViolation(RuleId.CREDENTIAL_INVALID, "operator key is not recognized"));
    }
}
