// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.identity.BundleId;

import java.util.Optional;

public record RetireRequest(String replacementBundleId) {
    public Optional<BundleId> liftReplacement() {
        return Optional.ofNullable(replacementBundleId).map(BundleId::of);
    }
}
