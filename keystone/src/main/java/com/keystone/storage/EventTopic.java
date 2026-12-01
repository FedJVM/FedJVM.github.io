// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import java.util.Objects;

public record EventTopic<T>(String name, Class<T> payloadType) {
    public EventTopic {
        Objects.requireNonNull(name, "name required");
        Objects.requireNonNull(payloadType, "payloadType required");
    }
}
