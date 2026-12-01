// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.federation;

import com.keystone.domain.federation.WebhookDelivery;

import java.time.Instant;

public record WebhookDeliveryView(
    String deliveryId,
    String eventType,
    String status,
    int attempts,
    Integer lastResponseStatus,
    String lastError,
    Instant createdAt,
    Instant updatedAt
) {
    public static WebhookDeliveryView of(WebhookDelivery delivery) {
        return new WebhookDeliveryView(
            delivery.deliveryId().value(),
            delivery.eventType(),
            delivery.status().name(),
            delivery.attempts(),
            delivery.lastResponseStatus().orElse(null),
            delivery.lastError().orElse(null),
            delivery.createdAt(),
            delivery.updatedAt());
    }
}
