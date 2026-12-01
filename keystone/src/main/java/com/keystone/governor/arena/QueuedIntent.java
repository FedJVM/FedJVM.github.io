// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.arena.ValidatedPlayerIntent;

record QueuedIntent(ValidatedPlayerIntent intent, float inputIntervalMs) {}
