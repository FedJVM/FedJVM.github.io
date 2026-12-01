// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.socket;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.mutation.ResourceNotFound;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;
import com.keystone.governor.arena.AuthoritativeArenaGovernor;
import com.keystone.governor.social.SocialGraphGovernor;
import com.keystone.security.SessionTokenCodec;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Clock;
import java.util.List;
import java.util.Map;

@Component
public class ArenaHandshakeInterceptor implements HandshakeInterceptor {
    private static final String TOKEN_PARAMETER = "token";

    private final SessionTokenCodec sessionTokens;
    private final AuthoritativeArenaGovernor arenaGovernor;
    private final SocialGraphGovernor socialGovernor;
    private final List<String> portalOrigins;
    private final Clock clock;

    public ArenaHandshakeInterceptor(
        SessionTokenCodec sessionTokens,
        AuthoritativeArenaGovernor arenaGovernor,
        SocialGraphGovernor socialGovernor,
        KeystoneProperties properties,
        Clock clock
    ) {
        this.sessionTokens = sessionTokens;
        this.arenaGovernor = arenaGovernor;
        this.socialGovernor = socialGovernor;
        this.portalOrigins = properties.security().portalOrigins();
        this.clock = clock;
    }

    @Override
    public boolean beforeHandshake(
        ServerHttpRequest request,
        ServerHttpResponse response,
        WebSocketHandler handler,
        Map<String, Object> attributes
    ) {
        try {
            var query = UriComponentsBuilder.fromUri(request.getURI()).build();
            PlayerCapability capability = sessionTokens.verify(query.getQueryParams().getFirst(TOKEN_PARAMETER), clock.instant());
            MatchId matchId = MatchId.of(lastPathSegment(request.getURI().getPath()));
            requireAllowedOrigin(capability, request.getHeaders().getOrigin());
            socialGovernor.requireInGoodStanding(capability.playerId());
            arenaGovernor.requireRostered(matchId, capability.playerId());
            attributes.put(ArenaSocketAttributes.CAPABILITY, capability);
            attributes.put(ArenaSocketAttributes.MATCH_ID, matchId);
            return true;
        } catch (ConstraintViolation violation) {
            response.setStatusCode(violation.rule() == RuleId.CREDENTIAL_INVALID || violation.rule() == RuleId.SESSION_EXPIRED
                ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN);
            return false;
        } catch (ResourceNotFound missing) {
            response.setStatusCode(HttpStatus.NOT_FOUND);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler handler, Exception failure) {
    }

    private void requireAllowedOrigin(PlayerCapability capability, String originHeader) {
        if (capability.boundOrigin().isPresent()) {
            if (!capability.boundOrigin().get().matchesHeader(originHeader)) {
                throw new ConstraintViolation(RuleId.ORIGIN_MISMATCH, "embed sessions only connect from their partner's origin");
            }
            return;
        }
        if (originHeader != null && !portalOrigins.isEmpty() && !portalOrigins.contains(originHeader)) {
            throw new ConstraintViolation(RuleId.ORIGIN_MISMATCH, "portal sessions only connect from the Keystone portal");
        }
    }

    private static String lastPathSegment(String path) {
        return path.substring(path.lastIndexOf('/') + 1);
    }
}
