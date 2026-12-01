// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.federation;

import com.keystone.domain.asset.GameBundleManifest;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

public record ResourceQuotaByteLimit(long maxBytes) {
    public static final ResourceQuotaByteLimit LIGHTWEIGHT_CEILING =
        new ResourceQuotaByteLimit(GameBundleManifest.LIGHTWEIGHT_CEILING_BYTES);

    public ResourceQuotaByteLimit {
        long requested = maxBytes;
        Constraints.require(requested > 0L && requested <= GameBundleManifest.LIGHTWEIGHT_CEILING_BYTES, RuleId.QUOTA_RANGE,
            () -> "quota must be within (0, " + GameBundleManifest.LIGHTWEIGHT_CEILING_BYTES + "] but was " + requested);
    }
}
