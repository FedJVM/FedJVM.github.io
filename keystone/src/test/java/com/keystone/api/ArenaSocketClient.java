// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.api;

import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

final class ArenaSocketClient implements WebSocket.Listener, AutoCloseable {
    private static final Duration RECEIVE_TIMEOUT = Duration.ofSeconds(5);

    private final BlockingQueue<JsonNode> received = new LinkedBlockingQueue<>();
    private final StringBuilder partialText = new StringBuilder();
    private WebSocket socket;

    static ArenaSocketClient connect(int port, String matchId, String token, String origin) {
        ArenaSocketClient client = new ArenaSocketClient();
        WebSocket.Builder builder = HttpClient.newHttpClient().newWebSocketBuilder();
        if (origin != null) {
            builder.header("Origin", origin);
        }
        client.socket = builder
            .buildAsync(URI.create("ws://localhost:" + port + "/ws/arena/" + matchId + "?token=" + token), client)
            .join();
        return client;
    }

    void sendJson(Object frame) {
        socket.sendText(ApiClient.toJson(frame), true).join();
    }

    void sendBinary(ByteBuffer frame) {
        socket.sendBinary(frame, true).join();
    }

    JsonNode awaitMessage(String type) {
        try {
            long deadline = System.nanoTime() + RECEIVE_TIMEOUT.toNanos();
            while (System.nanoTime() < deadline) {
                JsonNode message = received.poll(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
                if (message != null && type.equals(message.path("type").asString())) {
                    return message.path("payload");
                }
            }
            throw new AssertionError("no '" + type + "' message within " + RECEIVE_TIMEOUT);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted", interrupted);
        }
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
        partialText.append(data);
        if (last) {
            received.add(ApiClient.parse(partialText.toString()));
            partialText.setLength(0);
        }
        webSocket.request(1);
        return null;
    }

    @Override
    public void close() {
        socket.sendClose(WebSocket.NORMAL_CLOSURE, "done").join();
    }
}
