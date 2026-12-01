// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import java.util.function.Consumer;

public interface EventBus {
    <T> void publish(EventTopic<T> topic, T payload);

    <T> void subscribe(EventTopic<T> topic, Consumer<T> consumer);
}
