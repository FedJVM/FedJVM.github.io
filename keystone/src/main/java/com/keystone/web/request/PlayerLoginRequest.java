// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.identity.PlayerId;

public record PlayerLoginRequest(String playerId, String password) {
    public PlayerId liftPlayerId() {
        return PlayerId.of(playerId);
    }
}
