// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import com.keystone.domain.identity.TenantId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.HashSet;
import java.util.Set;

public sealed interface Rollout permits Rollout.AllPartners, Rollout.SelectedPartners {
    AllPartners ALL_PARTNERS = new AllPartners();

    boolean includes(TenantId tenantId);

    Rollout widenedBy(Rollout addition);

    record AllPartners() implements Rollout {
        @Override
        public boolean includes(TenantId tenantId) {
            return true;
        }

        @Override
        public Rollout widenedBy(Rollout addition) {
            return this;
        }
    }

    record SelectedPartners(Set<TenantId> tenantIds) implements Rollout {
        public SelectedPartners {
            tenantIds = Set.copyOf(tenantIds);
            Constraints.require(!tenantIds.isEmpty(), RuleId.ROLLOUT_TARGETS,
                () -> "a selective rollout must name at least one partner");
        }

        @Override
        public boolean includes(TenantId tenantId) {
            return tenantIds.contains(tenantId);
        }

        @Override
        public Rollout widenedBy(Rollout addition) {
            return switch (addition) {
                case AllPartners all -> all;
                case SelectedPartners selected -> {
                    Set<TenantId> union = new HashSet<>(tenantIds);
                    union.addAll(selected.tenantIds());
                    yield new SelectedPartners(union);
                }
            };
        }
    }
}
