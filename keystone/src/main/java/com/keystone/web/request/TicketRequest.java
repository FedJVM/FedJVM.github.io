// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.asset.SemVer;
import com.keystone.domain.identity.GameId;

public record TicketRequest(String gameId, String clientVersion) {
    public GameId liftGameId() {
        return GameId.of(gameId);
    }

    public SemVer liftClientVersion() {
        return SemVer.parse(clientVersion);
    }
}
