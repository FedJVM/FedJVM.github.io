// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage.inmemory;

import com.keystone.storage.EventBus;
import com.keystone.storage.EventTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

@InMemoryInfrastructure
public class InMemoryEventBus implements EventBus {
    private static final Logger log = LoggerFactory.getLogger(InMemoryEventBus.class);

    private final Map<String, List<Consumer<Object>>> consumersByTopic = new ConcurrentHashMap<>();

    @Override
    public <T> void publish(EventTopic<T> topic, T payload) {
        T checkedPayload = topic.payloadType().cast(payload);
        for (Consumer<Object> consumer : consumersByTopic.getOrDefault(topic.name(), List.of())) {
            try {
                consumer.accept(checkedPayload);
            } catch (RuntimeException consumerFailure) {
                log.warn("Consumer of {} failed: {}", topic.name(), consumerFailure.toString());
            }
        }
    }

    @Override
    public <T> void subscribe(EventTopic<T> topic, Consumer<T> consumer) {
        consumersByTopic
            .computeIfAbsent(topic.name(), newTopic -> new CopyOnWriteArrayList<>())
            .add(payload -> consumer.accept(topic.payloadType().cast(payload)));
    }
}
