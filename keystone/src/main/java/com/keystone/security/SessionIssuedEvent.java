// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.security;

import jdk.jfr.Category;
import jdk.jfr.Description;
import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;

@Name("com.keystone.SessionIssued")
@Label("Player Session Issued")
@Category({"Keystone", "Security"})
@Description("A player session token was issued. Only a token fingerprint prefix is recorded, never the token.")
public class SessionIssuedEvent extends Event {
    @Label("Session")
    String sessionId;

    @Label("Player")
    String playerId;

    @Label("Partner Tenant")
    String tenantId;

    @Label("Token Fingerprint Prefix")
    String tokenFingerprintPrefix;

    static void commitFor(String sessionId, String playerId, String tenantId, RedactedSecret token) {
        SessionIssuedEvent event = new SessionIssuedEvent();
        if (!event.isEnabled()) {
            return;
        }
        event.sessionId = sessionId;
        event.playerId = playerId;
        event.tenantId = tenantId;
        event.tokenFingerprintPrefix = token.fingerprintPrefix();
        event.commit();
    }
}
