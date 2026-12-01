// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.social;

import com.keystone.domain.social.PlayerAccount;
import com.keystone.domain.social.PlayerGraphResource;

public record PlayerProfileView(
    String playerId,
    String displayName,
    int skillRating,
    String region,
    String standing,
    String originTenantId
) {
    public static PlayerProfileView of(PlayerAccount account, PlayerGraphResource node) {
        return new PlayerProfileView(
            account.playerId().value(),
            account.displayName().value(),
            node.skillRating().mmr(),
            node.preferredRegion().code(),
            node.describeState(),
            account.origin().tenantId().map(Object::toString).orElse(null));
    }
}
