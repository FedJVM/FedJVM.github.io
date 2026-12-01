// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.domain.asset.SemVer;
import com.keystone.domain.identity.RulesetId;

import java.util.List;
import java.util.Objects;

public record ReleaseUpload(SemVer version, RulesetId rulesetId, List<UploadedAsset> assets) {
    public ReleaseUpload {
        Objects.requireNonNull(version, "version required");
        Objects.requireNonNull(rulesetId, "rulesetId required");
        assets = List.copyOf(assets);
    }
}
