// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.request;

import com.keystone.domain.asset.SemVer;
import com.keystone.domain.identity.RulesetId;
import com.keystone.domain.rules.Constraints;
import com.keystone.governor.asset.ReleaseUpload;

import java.util.List;

public record ReleaseUploadRequest(String version, String rulesetId, List<AssetUploadRequest> assets) {
    public ReleaseUpload lift() {
        return new ReleaseUpload(
            SemVer.parse(version),
            RulesetId.of(rulesetId),
            Constraints.requirePresent(assets, "assets").stream().map(AssetUploadRequest::lift).toList());
    }
}
