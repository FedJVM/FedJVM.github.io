// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.socket;

import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.governor.RejectionView;
import com.keystone.governor.arena.MatchViewSink;
import com.keystone.governor.arena.PlayerMatchView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ArenaSocketRegistry implements MatchViewSink {
    private static final Logger log = LoggerFactory.getLogger(ArenaSocketRegistry.class);
    private static final int SEND_TIME_LIMIT_MS = 1_000;
    private static final int SEND_BUFFER_LIMIT_BYTES = 512 * 1024;

    private final Map<MatchId, Map<PlayerId, WebSocketSession>> sessionsByMatch = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;

    public ArenaSocketRegistry(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    WebSocketSession register(MatchId matchId, PlayerId playerId, WebSocketSession session) {
        WebSocketSession concurrentSession = new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MS, SEND_BUFFER_LIMIT_BYTES);
        sessionsByMatch.computeIfAbsent(matchId, newMatch -> new ConcurrentHashMap<>()).put(playerId, concurrentSession);
        return concurrentSession;
    }

    void unregister(MatchId matchId, PlayerId playerId) {
        Map<PlayerId, WebSocketSession> sessions = sessionsByMatch.get(matchId);
        if (sessions != null) {
            sessions.remove(playerId);
        }
    }

    void send(WebSocketSession session, SocketEnvelope envelope) {
        try {
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(envelope)));
        } catch (IOException | IllegalStateException sendFailure) {
            log.debug("Dropping message to closed arena socket {}: {}", session.getId(), sendFailure.toString());
        }
    }

    @Override
    public boolean hasViewers(MatchId matchId) {
        return !sessionsByMatch.getOrDefault(matchId, Map.of()).isEmpty();
    }

    @Override
    public void deliverView(MatchId matchId, PlayerId playerId, PlayerMatchView view) {
        sessionFor(matchId, playerId).ifPresent(session -> send(session, new SocketEnvelope(SocketEnvelope.VIEW, view)));
    }

    @Override
    public void deliverRejection(MatchId matchId, PlayerId playerId, RejectionView rejection) {
        sessionFor(matchId, playerId).ifPresent(session -> send(session, new SocketEnvelope(SocketEnvelope.REJECTION, rejection)));
    }

    private Optional<WebSocketSession> sessionFor(MatchId matchId, PlayerId playerId) {
        return Optional.ofNullable(sessionsByMatch.getOrDefault(matchId, Map.of()).get(playerId));
    }
}
