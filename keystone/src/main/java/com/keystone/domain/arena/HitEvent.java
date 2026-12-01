// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.identity.PlayerId;

public record HitEvent(PlayerId attacker, PlayerId target, int damagePoints, boolean isElimination) {}
