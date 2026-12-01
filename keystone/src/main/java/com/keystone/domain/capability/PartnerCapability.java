// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.capability;

import com.keystone.domain.identity.TenantId;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.util.Objects;

public record PartnerCapability(TenantId tenantId) implements Capability {
    public PartnerCapability {
        Objects.requireNonNull(tenantId, "tenantId required");
    }

    @Override
    public Actor actor() {
        return new Actor(ActorKind.PARTNER, tenantId.value());
    }

    public void requireTenant(TenantId expectedTenant) {
        if (!tenantId.equals(expectedTenant)) {
            throw new ConstraintViolation(RuleId.CAPABILITY_SCOPE,
                "credentials for tenant " + tenantId + " cannot act on tenant " + expectedTenant);
        }
    }
}
