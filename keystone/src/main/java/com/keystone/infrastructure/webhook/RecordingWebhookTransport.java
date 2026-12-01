// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.infrastructure.webhook;

import com.keystone.governor.federation.WebhookRequest;
import com.keystone.governor.federation.WebhookTransport;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
@ConditionalOnProperty(name = "keystone.webhooks.transport", havingValue = "recording")
public class RecordingWebhookTransport implements WebhookTransport {
    private static final int ACCEPTED_STATUS = 200;

    private final List<WebhookRequest> recordedRequests = new CopyOnWriteArrayList<>();

    @Override
    public int send(WebhookRequest request) {
        recordedRequests.add(request);
        return ACCEPTED_STATUS;
    }

    public List<WebhookRequest> recordedRequests() {
        return List.copyOf(recordedRequests);
    }
}
