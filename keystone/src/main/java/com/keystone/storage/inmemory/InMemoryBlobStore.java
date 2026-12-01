// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage.inmemory;

import com.keystone.domain.asset.BlobContent;
import com.keystone.domain.asset.BlobCoordinate;
import com.keystone.storage.BlobStore;
import com.keystone.storage.StoredBlob;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@InMemoryInfrastructure
public class InMemoryBlobStore implements BlobStore {
    private final Map<BlobCoordinate, StoredBlob> blobsByCoordinate = new ConcurrentHashMap<>();

    @Override
    public void put(BlobCoordinate coordinate, BlobContent content, String contentType) {
        blobsByCoordinate.put(coordinate, new StoredBlob(content, contentType));
    }

    @Override
    public Optional<StoredBlob> get(BlobCoordinate coordinate) {
        return Optional.ofNullable(blobsByCoordinate.get(coordinate));
    }
}
