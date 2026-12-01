// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.asset;

import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.util.Arrays;
import java.util.Objects;

public final class BlobContent {
    private final byte[] bytes;

    private BlobContent(byte[] bytes) {
        this.bytes = bytes;
    }

    public static BlobContent copyOf(byte[] source) {
        Objects.requireNonNull(source, "source required");
        Constraints.require(source.length > 0, RuleId.ASSET_SIZE_POSITIVE, () -> "content must not be empty");
        return new BlobContent(Arrays.copyOf(source, source.length));
    }

    public byte[] toByteArray() {
        return Arrays.copyOf(bytes, bytes.length);
    }

    public long sizeBytes() {
        return bytes.length;
    }

    public SubresourceIntegrityHash subresourceIntegrity() {
        return SubresourceIntegrityHash.compute(bytes);
    }

    public Sha256Digest sha256() {
        return Sha256Digest.compute(bytes);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BlobContent content && Arrays.equals(bytes, content.bytes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(bytes);
    }

    @Override
    public String toString() {
        return "BlobContent[" + bytes.length + " bytes]";
    }
}
