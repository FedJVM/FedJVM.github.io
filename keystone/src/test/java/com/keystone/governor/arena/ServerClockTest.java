// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.arena;

import com.keystone.domain.TestRulesets;
import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.arena.RawIntentFrame;
import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.capability.SystemCapability;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.SessionId;
import com.keystone.domain.rules.IntentOutcome;
import com.keystone.governor.asset.AssetBundleGovernor;
import com.keystone.storage.MatchStateStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static com.keystone.TestProperties.RECORDING_WEBHOOKS;
import static com.keystone.TestProperties.TEST_SECRET;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {"keystone.simulation.clock-autostart=true", RECORDING_WEBHOOKS, TEST_SECRET})
class ServerClockTest {
    private static final PlayerId SHOOTER = PlayerId.of("clock-shooter");
    private static final PlayerId TARGET = PlayerId.of("clock-target");
    private static final int BURST_FRAMES = 6;

    @Autowired
    private AuthoritativeArenaGovernor arenaGovernor;

    @Autowired
    private MatchStateStore matchStore;

    @MockitoBean
    private AssetBundleGovernor assetGovernor;

    @Test
    void ticksAdvanceOnTheServerClockAndSpammedShotsStillRespectCooldown() throws InterruptedException {
        when(assetGovernor.matchRulesFor(any(), any())).thenReturn(TestRulesets.standard());
        MatchId matchId = arenaGovernor.createMatch(GameId.of("clock-game"),
            Map.of(SHOOTER, PlayerOrigin.DIRECT_PORTAL, TARGET, PlayerOrigin.DIRECT_PORTAL), new SystemCapability("test"));
        PlayerCapability shooter = new PlayerCapability(SHOOTER, SessionId.of("s1"), PlayerOrigin.DIRECT_PORTAL, Optional.empty(),
            Instant.now().plus(Duration.ofHours(1)));

        var started = (MatchSessionResource.ActiveSimulation) matchStore.find(matchId).orElseThrow();
        var direction = started.entities().get(TARGET).position().minus(started.entities().get(SHOOTER).position());
        int acceptedFrames = 0;
        for (int frame = 0; frame < BURST_FRAMES; frame++) {
            long viewTick = ((MatchSessionResource.ActiveSimulation) matchStore.find(matchId).orElseThrow()).serverTick().tick();
            RawIntentFrame shot = new RawIntentFrame(viewTick, 0f, 0f, 0f, 0f, 0f, true, null, direction.x(), direction.y(), direction.z());
            if (arenaGovernor.submitIntent(matchId, shooter, shot) instanceof IntentOutcome.Accepted<Integer>) {
                acceptedFrames++;
            }
        }
        assertEquals(BURST_FRAMES, acceptedFrames, "input buffer holds the burst");

        Thread.sleep(Duration.ofMillis(400));
        var later = assertInstanceOf(MatchSessionResource.ActiveSimulation.class, matchStore.find(matchId).orElseThrow());
        assertTrue(later.serverTick().tick() >= 10, "server clock advanced on its own to tick " + later.serverTick());
        int damageTaken = TestRulesets.MAX_HEALTH - later.entities().get(TARGET).healthPoints();
        assertTrue(damageTaken <= 2 * TestRulesets.DAMAGE,
            "six spammed frames drain one per tick, so a four-tick cooldown allows at most two shots, took " + damageTaken);
    }
}
