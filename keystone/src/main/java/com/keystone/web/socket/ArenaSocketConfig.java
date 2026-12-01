// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.socket;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class ArenaSocketConfig implements WebSocketConfigurer {
    public static final String ARENA_SOCKET_PATH = "/ws/arena/{matchId}";
    private static final String ORIGINS_CHECKED_BY_INTERCEPTOR = "*";

    private final ArenaSocketHandler handler;
    private final ArenaHandshakeInterceptor handshakeInterceptor;

    public ArenaSocketConfig(ArenaSocketHandler handler, ArenaHandshakeInterceptor handshakeInterceptor) {
        this.handler = handler;
        this.handshakeInterceptor = handshakeInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, ARENA_SOCKET_PATH)
            .addInterceptors(handshakeInterceptor)
            .setAllowedOriginPatterns(ORIGINS_CHECKED_BY_INTERCEPTOR);
    }
}
