// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web.socket;

public record SocketEnvelope(String type, Object payload) {
    public static final String VIEW = "view";
    public static final String REJECTION = "rejection";
    public static final String QUEUED = "queued";
}
