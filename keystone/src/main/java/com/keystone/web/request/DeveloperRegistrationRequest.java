// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.identity.DisplayName;

public record DeveloperRegistrationRequest(String displayName) {
    public DisplayName liftDisplayName() {
        return new DisplayName(displayName);
    }
}
