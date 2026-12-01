// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import java.util.Map;

public record PartnerThemeView(
    String tenantId,
    Map<String, String> cssVariables,
    Map<String, String> spriteOverrides,
    float gravityMultiplier,
    int matchDurationSeconds
) {}
