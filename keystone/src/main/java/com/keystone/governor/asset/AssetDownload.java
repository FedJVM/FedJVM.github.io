// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.domain.asset.BlobContent;
import com.keystone.domain.asset.Sha256Digest;
import com.keystone.domain.asset.SubresourceIntegrityHash;

public record AssetDownload(
    BlobContent content,
    String contentType,
    SubresourceIntegrityHash subresourceIntegrity,
    Sha256Digest sha256
) {}
