// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.federation;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.federation.DeliveryStatus;
import com.keystone.domain.federation.PartnerSiteResource;
import com.keystone.domain.federation.WebhookDelivery;
import com.keystone.domain.federation.WebhookEndpoint;
import com.keystone.domain.federation.WebhookSigningKey;
import com.keystone.security.CryptographicDigests;
import com.keystone.security.SsrfInetAddressFilter;
import com.keystone.storage.PartnerDirectory;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
public class WebhookDispatcher {
    public static final String SIGNATURE_HEADER = "X-Keystone-Signature";
    public static final String EVENT_HEADER = "X-Keystone-Event";
    public static final String DELIVERY_HEADER = "X-Keystone-Delivery";
    private static final int SUCCESS_STATUS_FLOOR = 200;
    private static final int SUCCESS_STATUS_CEILING = 299;
    private static final int BACKOFF_MULTIPLIER = 2;

    private final WebhookTransport transport;
    private final PartnerDirectory directory;
    private final SsrfInetAddressFilter ssrfFilter;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final KeystoneProperties.Webhooks settings;
    private final ExecutorService deliveryThreads = Executors.newVirtualThreadPerTaskExecutor();

    public WebhookDispatcher(
        WebhookTransport transport,
        PartnerDirectory directory,
        SsrfInetAddressFilter ssrfFilter,
        ObjectMapper objectMapper,
        Clock clock,
        KeystoneProperties properties
    ) {
        this.transport = transport;
        this.directory = directory;
        this.ssrfFilter = ssrfFilter;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.settings = properties.webhooks();
    }

    public Optional<WebhookDelivery> dispatch(PartnerSiteResource partner, String eventType, Object payload) {
        if (partner.webhook().isEmpty()) {
            return Optional.empty();
        }
        WebhookEndpoint endpoint = partner.webhook().get();
        ssrfFilter.requireSafeSyntax(endpoint.uri());
        String body = objectMapper.writeValueAsString(payload);
        WebhookDelivery delivery = WebhookDelivery.pending(partner.tenantId(), eventType, clock.instant());
        directory.saveDelivery(delivery);
        deliveryThreads.submit(() -> deliverWithRetries(delivery, endpoint, partner.webhookSigningKey(), body));
        return Optional.of(delivery);
    }

    public static String signature(long timestampEpochSecond, String body, WebhookSigningKey key) {
        return "t=" + timestampEpochSecond + ",v1="
            + CryptographicDigests.signHmacSha256Hex(timestampEpochSecond + "." + body, key.secret());
    }

    @PreDestroy
    void stopDeliveries() {
        deliveryThreads.shutdownNow();
    }

    private void deliverWithRetries(WebhookDelivery pending, WebhookEndpoint endpoint, WebhookSigningKey key, String body) {
        WebhookDelivery current = pending;
        Duration backoff = settings.initialBackoff();
        for (int attempt = 1; attempt <= settings.maxAttempts(); attempt++) {
            boolean isFinalAttempt = attempt == settings.maxAttempts();
            current = attemptDelivery(current, endpoint, key, body, isFinalAttempt);
            directory.saveDelivery(current);
            if (current.status() != DeliveryStatus.PENDING) {
                return;
            }
            if (!pauseBeforeRetry(backoff)) {
                return;
            }
            backoff = backoff.multipliedBy(BACKOFF_MULTIPLIER);
        }
    }

    private WebhookDelivery attemptDelivery(
        WebhookDelivery current,
        WebhookEndpoint endpoint,
        WebhookSigningKey key,
        String body,
        boolean isFinalAttempt
    ) {
        long timestamp = clock.instant().getEpochSecond();
        Map<String, String> headers = Map.of(
            "Content-Type", "application/json",
            SIGNATURE_HEADER, signature(timestamp, body, key),
            EVENT_HEADER, current.eventType(),
            DELIVERY_HEADER, current.deliveryId().value());
        try {
            int status = transport.send(new WebhookRequest(endpoint.uri(), headers, body, settings.requestTimeout()));
            if (status >= SUCCESS_STATUS_FLOOR && status <= SUCCESS_STATUS_CEILING) {
                return current.succeeded(status, clock.instant());
            }
            return current.failed(Optional.of(status), "partner responded with HTTP " + status, isFinalAttempt, clock.instant());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return current.failed(Optional.empty(), "delivery interrupted", true, clock.instant());
        } catch (IOException | RuntimeException failure) {
            return current.failed(Optional.empty(), failure.getClass().getSimpleName() + ": " + failure.getMessage(),
                isFinalAttempt, clock.instant());
        }
    }

    private static boolean pauseBeforeRetry(Duration backoff) {
        try {
            Thread.sleep(backoff);
            return true;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
