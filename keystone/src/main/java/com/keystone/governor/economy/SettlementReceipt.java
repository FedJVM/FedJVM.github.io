// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.economy;

import java.time.Instant;
import java.util.Map;

public record SettlementReceipt(
    String matchId,
    Map<String, Long> rewardsByPlayer,
    Map<String, Long> royaltiesByTenant,
    Instant settledAt
) {}
