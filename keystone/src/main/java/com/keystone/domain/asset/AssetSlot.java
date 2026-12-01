// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

public enum AssetSlot {
    CORE_PHYSICS_ENGINE(true),
    ANTICHEAT_CHALLENGE_MODULE(true),
    UI_STYLESHEET(false),
    CLAN_BANNER_SPRITE(false),
    HUD_ICON_ATLAS(false),
    LOBBY_AUDIO_LOOP(false);

    private final boolean isAuthoritativeProtected;

    AssetSlot(boolean isAuthoritativeProtected) {
        this.isAuthoritativeProtected = isAuthoritativeProtected;
    }

    public boolean isAuthoritativeProtected() {
        return isAuthoritativeProtected;
    }
}
