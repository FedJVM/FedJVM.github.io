// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.social;

import java.time.Instant;

public record PlayerSessionView(
    String sessionToken,
    String sessionId,
    String playerId,
    String originTenantId,
    String boundOrigin,
    Instant expiresAt
) {}
