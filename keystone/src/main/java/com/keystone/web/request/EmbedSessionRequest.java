// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.asset.SemVer;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.social.Region;
import com.keystone.governor.federation.EmbedRequest;

public record EmbedSessionRequest(String externalUserId, String gameId, String clientVersion, String region) {
    public EmbedRequest lift() {
        return new EmbedRequest(
            Constraints.requirePresent(externalUserId, "externalUserId"),
            GameId.of(gameId),
            SemVer.parse(clientVersion),
            new Region(region));
    }
}
