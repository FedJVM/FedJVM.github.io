// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.asset.Rollout;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public record GoLiveRequest(List<String> tenantIds) {
    public Rollout liftRollout() {
        List<String> requested = Optional.ofNullable(tenantIds).orElse(List.of());
        if (requested.isEmpty()) {
            return Rollout.ALL_PARTNERS;
        }
        try {
            return new Rollout.SelectedPartners(requested.stream().map(TenantId::of).collect(Collectors.toSet()));
        } catch (IllegalArgumentException malformed) {
            throw new ConstraintViolation(RuleId.ROLLOUT_TARGETS, "rollout tenant ids are malformed");
        }
    }
}
