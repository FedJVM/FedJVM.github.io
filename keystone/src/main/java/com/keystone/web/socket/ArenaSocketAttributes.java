// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.socket;

import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.identity.MatchId;

import java.util.Map;

final class ArenaSocketAttributes {
    static final String CAPABILITY = "keystone.capability";
    static final String MATCH_ID = "keystone.matchId";

    private ArenaSocketAttributes() {}

    static PlayerCapability capabilityOf(Map<String, Object> attributes) {
        return (PlayerCapability) attributes.get(CAPABILITY);
    }

    static MatchId matchIdOf(Map<String, Object> attributes) {
        return (MatchId) attributes.get(MATCH_ID);
    }
}
