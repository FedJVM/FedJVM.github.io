// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.federation;

import com.keystone.governor.social.PlayerSessionView;

public record EmbedSessionView(PlayerSessionView session, String verifiedClientVersion, String gameId) {}
