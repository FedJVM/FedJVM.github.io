// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.federation;

import com.keystone.domain.identity.TenantId;

public interface PartnerUpdateChannel {
    void push(TenantId tenantId, BundleUpdateNotice notice);
}
