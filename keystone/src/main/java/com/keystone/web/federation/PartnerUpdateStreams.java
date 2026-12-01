// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.federation;

import com.keystone.domain.identity.TenantId;
import com.keystone.governor.federation.BundleUpdateNotice;
import com.keystone.governor.federation.PartnerUpdateChannel;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class PartnerUpdateStreams implements PartnerUpdateChannel {
    private static final Duration STREAM_TIMEOUT = Duration.ofMinutes(30);
    private static final String BUNDLE_UPDATED_EVENT_NAME = "BundleUpdatedEvent";

    private final Map<TenantId, List<SseEmitter>> streamsByTenant = new ConcurrentHashMap<>();

    public SseEmitter open(TenantId tenantId) {
        SseEmitter stream = new SseEmitter(STREAM_TIMEOUT.toMillis());
        streamsByTenant.computeIfAbsent(tenantId, newTenant -> new CopyOnWriteArrayList<>()).add(stream);
        stream.onCompletion(() -> close(tenantId, stream));
        stream.onTimeout(() -> close(tenantId, stream));
        stream.onError(failure -> close(tenantId, stream));
        return stream;
    }

    @Override
    public void push(TenantId tenantId, BundleUpdateNotice notice) {
        for (SseEmitter stream : streamsByTenant.getOrDefault(tenantId, List.of())) {
            try {
                stream.send(SseEmitter.event().name(BUNDLE_UPDATED_EVENT_NAME).id(notice.bundleId()).data(notice));
            } catch (IOException | IllegalStateException disconnected) {
                close(tenantId, stream);
            }
        }
    }

    private void close(TenantId tenantId, SseEmitter stream) {
        streamsByTenant.getOrDefault(tenantId, List.of()).remove(stream);
    }
}
