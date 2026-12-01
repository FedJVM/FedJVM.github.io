// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.infrastructure.webhook;

import com.keystone.governor.federation.WebhookRequest;
import com.keystone.governor.federation.WebhookTransport;
import com.keystone.security.SsrfInetAddressFilter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Component
@ConditionalOnProperty(name = "keystone.webhooks.transport", havingValue = "http", matchIfMissing = true)
public class HttpWebhookTransport implements WebhookTransport {
    private final HttpClient httpClient = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NEVER)
        .build();
    private final SsrfInetAddressFilter ssrfFilter;

    public HttpWebhookTransport(SsrfInetAddressFilter ssrfFilter) {
        this.ssrfFilter = ssrfFilter;
    }

    @Override
    public int send(WebhookRequest request) throws IOException, InterruptedException {
        ssrfFilter.requireResolvesPublicly(request.uri());
        HttpRequest.Builder builder = HttpRequest.newBuilder(request.uri())
            .timeout(request.timeout())
            .POST(HttpRequest.BodyPublishers.ofString(request.body()));
        request.headers().forEach(builder::header);
        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}
