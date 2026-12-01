// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.mutation;

public final class ResourceNotFound extends RuntimeException {
    private final ResourceRef resource;

    public ResourceNotFound(ResourceRef resource) {
        super(resource + " not found", null, false, false);
        this.resource = resource;
    }

    public ResourceRef resource() {
        return resource;
    }
}
