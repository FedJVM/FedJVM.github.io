// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import java.util.Objects;

public record BlobCoordinate(String bucket, String objectKey) {
    public BlobCoordinate {
        Objects.requireNonNull(bucket, "bucket required");
        Objects.requireNonNull(objectKey, "objectKey required");
    }

    @Override
    public String toString() {
        return bucket + "/" + objectKey;
    }
}
