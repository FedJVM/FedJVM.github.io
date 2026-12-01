// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.federation;

import com.keystone.domain.identity.DeliveryId;
import com.keystone.domain.identity.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record WebhookDelivery(
    DeliveryId deliveryId,
    TenantId tenantId,
    String eventType,
    int attempts,
    DeliveryStatus status,
    Optional<Integer> lastResponseStatus,
    Optional<String> lastError,
    Instant createdAt,
    Instant updatedAt
) {
    public WebhookDelivery {
        Objects.requireNonNull(deliveryId, "deliveryId required");
        Objects.requireNonNull(tenantId, "tenantId required");
        Objects.requireNonNull(eventType, "eventType required");
        Objects.requireNonNull(status, "status required");
        Objects.requireNonNull(lastResponseStatus, "lastResponseStatus required");
        Objects.requireNonNull(lastError, "lastError required");
        Objects.requireNonNull(createdAt, "createdAt required");
        Objects.requireNonNull(updatedAt, "updatedAt required");
    }

    public static WebhookDelivery pending(TenantId tenantId, String eventType, Instant at) {
        return new WebhookDelivery(
            DeliveryId.generate(), tenantId, eventType, 0, DeliveryStatus.PENDING, Optional.empty(), Optional.empty(), at, at);
    }

    public WebhookDelivery succeeded(int responseStatus, Instant at) {
        return new WebhookDelivery(deliveryId, tenantId, eventType, attempts + 1, DeliveryStatus.DELIVERED,
            Optional.of(responseStatus), Optional.empty(), createdAt, at);
    }

    public WebhookDelivery failed(Optional<Integer> responseStatus, String error, boolean isFinalAttempt, Instant at) {
        DeliveryStatus nextStatus = isFinalAttempt ? DeliveryStatus.FAILED : DeliveryStatus.PENDING;
        return new WebhookDelivery(deliveryId, tenantId, eventType, attempts + 1, nextStatus,
            responseStatus, Optional.of(error), createdAt, at);
    }
}
