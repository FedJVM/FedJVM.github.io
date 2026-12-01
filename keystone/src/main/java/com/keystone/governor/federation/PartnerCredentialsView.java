// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.federation;

public record PartnerCredentialsView(String tenantId, String apiKey, String webhookSigningKey, String standing) {}
