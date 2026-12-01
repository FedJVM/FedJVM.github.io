// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.identity.DisplayName;
import com.keystone.domain.social.Region;

public record PlayerRegistrationRequest(String displayName, String password, String region) {
    public DisplayName liftDisplayName() {
        return new DisplayName(displayName);
    }

    public Region liftRegion() {
        return new Region(region);
    }
}
