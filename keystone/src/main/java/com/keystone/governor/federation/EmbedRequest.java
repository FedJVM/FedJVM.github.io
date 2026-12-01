// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.federation;

import com.keystone.domain.asset.SemVer;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.social.Region;

import java.util.Objects;

public record EmbedRequest(String externalUserId, GameId gameId, SemVer clientVersion, Region region) {
    public EmbedRequest {
        Objects.requireNonNull(externalUserId, "externalUserId required");
        Objects.requireNonNull(gameId, "gameId required");
        Objects.requireNonNull(clientVersion, "clientVersion required");
        Objects.requireNonNull(region, "region required");
    }
}
