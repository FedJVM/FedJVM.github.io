// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.anticheat;

import com.keystone.domain.anticheat.InputTelemetryResource;
import com.keystone.domain.anticheat.TrustScoreVector;
import com.keystone.domain.anticheat.VerdictState;
import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.arena.ServerTick;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.SessionId;
import com.keystone.domain.TestRulesets;
import com.keystone.governor.arena.TelemetryBatch;
import com.keystone.governor.social.SocialGraphGovernor;
import com.keystone.domain.identity.DisplayName;
import com.keystone.domain.social.Region;
import com.keystone.storage.MatchStateStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.keystone.TestProperties.DETERMINISTIC_CLOCK;
import static com.keystone.TestProperties.RECORDING_WEBHOOKS;
import static com.keystone.TestProperties.TEST_SECRET;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {DETERMINISTIC_CLOCK, RECORDING_WEBHOOKS, TEST_SECRET})
class AntiCheatTelemetryTest {
    private static final float ROBOTIC_INTERVAL_MS = 15.625f;
    private static final Region REGION = new Region("eu-central-1");

    @Autowired
    private AntiCheatGovernor antiCheatGovernor;

    @Autowired
    private MatchStateStore matchStore;

    @Autowired
    private SocialGraphGovernor socialGovernor;

    @Test
    void aimbotTelemetryQuarantinesTheMatchAndHumanTelemetryDoesNot() {
        PlayerId human = PlayerId.of(socialGovernor.registerPortalPlayer(new DisplayName("Human Hana"), "correct-horse-battery", REGION).playerId());
        PlayerId bot = PlayerId.of(socialGovernor.registerPortalPlayer(new DisplayName("Bot Bob"), "correct-horse-battery", REGION).playerId());
        MatchId matchId = MatchId.generate();
        matchStore.save(new MatchSessionResource.LobbyForming(matchId, GameId.of("g1"), TestRulesets.standard(),
            Map.of(human, PlayerOrigin.DIRECT_PORTAL, bot, PlayerOrigin.DIRECT_PORTAL), Instant.now())
            .lockRosterAndSeed(1L, Instant.now()));

        List<InputTelemetryResource> samples = new ArrayList<>();
        for (int tick = 1; tick <= 6; tick++) {
            samples.add(sample(matchId, human, tick, 15f + tick * 3.7f, 12f, 0.4f));
            samples.add(sample(matchId, bot, tick, ROBOTIC_INTERVAL_MS, 179.5f, 0.99f));
        }
        List<TrustScoreVector> vectors = antiCheatGovernor.evaluateTelemetry(new TelemetryBatch(matchId, samples));

        TrustScoreVector botVector = vectors.stream().filter(vector -> vector.playerId().equals(bot)).findFirst().orElseThrow();
        TrustScoreVector humanVector = vectors.stream().filter(vector -> vector.playerId().equals(human)).findFirst().orElseThrow();
        assertEquals(VerdictState.QUARANTINE, botVector.verdictState());
        assertEquals(VerdictState.CLEAN, humanVector.verdictState());
        var voided = assertInstanceOf(MatchSessionResource.QuarantinedVoid.class, matchStore.find(matchId).orElseThrow());
        assertEquals(bot, voided.evidence().suspect());
        assertTrue(socialGovernor.collusionWeightBetween(bot, human) > 0f);
    }

    private static InputTelemetryResource sample(MatchId matchId, PlayerId playerId, long tick, float intervalMs, float aimDelta, float speedRatio) {
        return new InputTelemetryResource(SessionId.of("sess-" + playerId), matchId, playerId, new ServerTick(tick),
            intervalMs, aimDelta, speedRatio, Instant.now());
    }
}
