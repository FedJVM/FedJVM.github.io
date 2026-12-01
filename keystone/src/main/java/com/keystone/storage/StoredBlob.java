// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.asset.BlobContent;

import java.util.Objects;

public record StoredBlob(BlobContent content, String contentType) {
    public StoredBlob {
        Objects.requireNonNull(content, "content required");
        Objects.requireNonNull(contentType, "contentType required");
    }
}
