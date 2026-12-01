// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.asset.BlobCoordinate;
import com.keystone.domain.asset.BlobContent;

import java.util.Optional;

public interface BlobStore {
    void put(BlobCoordinate coordinate, BlobContent content, String contentType);

    Optional<StoredBlob> get(BlobCoordinate coordinate);
}
