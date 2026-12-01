// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.governor.RejectionView;

public interface MatchViewSink {
    boolean hasViewers(MatchId matchId);

    void deliverView(MatchId matchId, PlayerId playerId, PlayerMatchView view);

    void deliverRejection(MatchId matchId, PlayerId playerId, RejectionView rejection);
}
