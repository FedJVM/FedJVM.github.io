// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.social;

import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.federation.PartnerOriginDomain;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.SessionId;
import com.keystone.domain.identity.TenantId;
import com.keystone.security.SessionTokenCodec;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
public class PlayerSessions {
    private final SessionTokenCodec tokenCodec;

    public PlayerSessions(SessionTokenCodec tokenCodec) {
        this.tokenCodec = tokenCodec;
    }

    public PlayerSessionView issue(PlayerId playerId, PlayerOrigin origin, Optional<PartnerOriginDomain> boundOrigin, Instant expiresAt) {
        PlayerCapability capability = new PlayerCapability(playerId, SessionId.generate(), origin, boundOrigin, expiresAt);
        return new PlayerSessionView(
            tokenCodec.issue(capability).rawSecret(),
            capability.sessionId().value(),
            playerId.value(),
            origin.tenantId().map(TenantId::value).orElse(null),
            boundOrigin.map(PartnerOriginDomain::toString).orElse(null),
            expiresAt);
    }
}
