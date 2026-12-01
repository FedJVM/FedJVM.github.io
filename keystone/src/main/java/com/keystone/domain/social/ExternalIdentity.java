// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.social;

import com.keystone.domain.identity.TenantId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Objects;
import java.util.regex.Pattern;

public record ExternalIdentity(TenantId tenantId, String externalUserId) {
    private static final Pattern EXTERNAL_USER_ID = Pattern.compile("[A-Za-z0-9._:@-]{1,128}");

    public ExternalIdentity {
        Objects.requireNonNull(tenantId, "tenantId required");
        Constraints.requirePresent(externalUserId, "externalUserId");
        String candidate = externalUserId;
        Constraints.require(EXTERNAL_USER_ID.matcher(candidate).matches(), RuleId.IDENTIFIER_FORMAT,
            () -> "externalUserId must be 1-128 safe characters");
    }
}
