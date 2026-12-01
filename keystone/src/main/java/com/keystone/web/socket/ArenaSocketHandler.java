// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.socket;

import com.keystone.domain.arena.RawIntentFrame;
import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.IntentOutcome;
import com.keystone.domain.rules.Rejection;
import com.keystone.domain.rules.RuleId;
import com.keystone.governor.RejectionView;
import com.keystone.governor.arena.AuthoritativeArenaGovernor;
import com.keystone.web.IntentReceipt;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ArenaSocketHandler extends AbstractWebSocketHandler {
    private static final CloseStatus SESSION_EXPIRED = CloseStatus.POLICY_VIOLATION.withReason("session expired");

    private final AuthoritativeArenaGovernor arenaGovernor;
    private final ArenaSocketRegistry registry;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final Map<String, WebSocketSession> concurrentSessionsById = new ConcurrentHashMap<>();

    public ArenaSocketHandler(AuthoritativeArenaGovernor arenaGovernor, ArenaSocketRegistry registry, ObjectMapper objectMapper, Clock clock) {
        this.arenaGovernor = arenaGovernor;
        this.registry = registry;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        PlayerCapability capability = ArenaSocketAttributes.capabilityOf(session.getAttributes());
        MatchId matchId = ArenaSocketAttributes.matchIdOf(session.getAttributes());
        concurrentSessionsById.put(session.getId(), registry.register(matchId, capability.playerId(), session));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        try {
            submit(session, objectMapper.readValue(message.getPayload(), RawIntentFrame.class));
        } catch (JacksonException unreadable) {
            reject(session, new Rejection(RuleId.ENCODING_FORMAT, "intent frame is not valid JSON"));
        }
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) throws IOException {
        try {
            submit(session, BinaryIntentCodec.decode(message.getPayload()));
        } catch (ConstraintViolation malformed) {
            reject(session, malformed.toRejection());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        concurrentSessionsById.remove(session.getId());
        PlayerCapability capability = ArenaSocketAttributes.capabilityOf(session.getAttributes());
        registry.unregister(ArenaSocketAttributes.matchIdOf(session.getAttributes()), capability.playerId());
    }

    private void submit(WebSocketSession session, RawIntentFrame frame) throws IOException {
        PlayerCapability capability = ArenaSocketAttributes.capabilityOf(session.getAttributes());
        if (!clock.instant().isBefore(capability.expiresAt())) {
            session.close(SESSION_EXPIRED);
            return;
        }
        MatchId matchId = ArenaSocketAttributes.matchIdOf(session.getAttributes());
        switch (arenaGovernor.submitIntent(matchId, capability, frame)) {
            case IntentOutcome.Accepted<Integer> accepted -> registry.send(concurrentSessionFor(session),
                new SocketEnvelope(SocketEnvelope.QUEUED, new IntentReceipt(accepted.result())));
            case IntentOutcome.Rejected<Integer> rejected -> reject(session, rejected.rejection());
        }
    }

    private void reject(WebSocketSession session, Rejection rejection) {
        registry.send(concurrentSessionFor(session), new SocketEnvelope(SocketEnvelope.REJECTION, RejectionView.of(rejection)));
    }

    private WebSocketSession concurrentSessionFor(WebSocketSession session) {
        return concurrentSessionsById.getOrDefault(session.getId(), session);
    }
}
