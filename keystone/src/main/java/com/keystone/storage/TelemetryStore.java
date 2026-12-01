// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.anticheat.InputTelemetryResource;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.rules.RejectionFact;

import java.util.List;

public interface TelemetryStore {
    void append(List<InputTelemetryResource> samples);

    TelemetryWindowStats windowStats(MatchId matchId, PlayerId playerId);

    int recordRejection(MatchId matchId, PlayerId playerId, RejectionFact fact);

    List<RejectionFact> findRejections(MatchId matchId, PlayerId playerId);
}
