// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor;

import com.keystone.domain.rules.RejectionFact;
import com.keystone.governor.arena.MatchSettledEvent;
import com.keystone.governor.arena.TelemetryBatch;
import com.keystone.governor.asset.BundleUpdatedEvent;
import com.keystone.storage.EventTopic;

public final class EventTopics {
    public static final EventTopic<RejectionFact> REJECTIONS =
        new EventTopic<>("keystone.governance.rejections", RejectionFact.class);
    public static final EventTopic<TelemetryBatch> TELEMETRY =
        new EventTopic<>("keystone.arena.telemetry", TelemetryBatch.class);
    public static final EventTopic<MatchSettledEvent> MATCH_SETTLED =
        new EventTopic<>("keystone.arena.match-settled", MatchSettledEvent.class);
    public static final EventTopic<BundleUpdatedEvent> BUNDLE_UPDATES =
        new EventTopic<>("keystone.asset.bundle-updates", BundleUpdatedEvent.class);

    private EventTopics() {}
}
