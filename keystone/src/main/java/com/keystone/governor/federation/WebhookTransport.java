// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.federation;

import java.io.IOException;

public interface WebhookTransport {
    int send(WebhookRequest request) throws IOException, InterruptedException;
}
