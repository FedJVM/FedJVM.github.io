// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.identity;

import java.util.Objects;
import java.util.Optional;

public sealed interface PlayerOrigin permits PlayerOrigin.DirectPortal, PlayerOrigin.PartnerSite {
    DirectPortal DIRECT_PORTAL = new DirectPortal();

    Optional<TenantId> tenantId();

    static PlayerOrigin viaPartner(TenantId tenantId) {
        return new PartnerSite(tenantId);
    }

    static PlayerOrigin from(Optional<TenantId> tenantId) {
        return tenantId.<PlayerOrigin>map(PartnerSite::new).orElse(DIRECT_PORTAL);
    }

    record DirectPortal() implements PlayerOrigin {
        @Override
        public Optional<TenantId> tenantId() {
            return Optional.empty();
        }
    }

    record PartnerSite(TenantId partnerTenantId) implements PlayerOrigin {
        public PartnerSite {
            Objects.requireNonNull(partnerTenantId, "partnerTenantId required");
        }

        @Override
        public Optional<TenantId> tenantId() {
            return Optional.of(partnerTenantId);
        }
    }
}
