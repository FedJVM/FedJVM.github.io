// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.identity.DisplayName;
import com.keystone.domain.identity.GameId;

public record GameRegistrationRequest(String gameId, String title) {
    public GameId liftGameId() {
        return GameId.of(gameId);
    }

    public DisplayName liftTitle() {
        return new DisplayName(title);
    }
}
