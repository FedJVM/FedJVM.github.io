// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.api;

import com.keystone.domain.arena.RawIntentFrame;
import com.keystone.domain.identity.MatchId;
import com.keystone.governor.arena.AuthoritativeArenaGovernor;
import com.keystone.governor.social.SocialGraphGovernor;
import com.keystone.domain.identity.PlayerId;
import com.keystone.web.socket.BinaryIntentCodec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;

import static com.keystone.TestProperties.DETERMINISTIC_CLOCK;
import static com.keystone.TestProperties.RECORDING_WEBHOOKS;
import static com.keystone.TestProperties.TEST_OPERATOR;
import static com.keystone.TestProperties.TEST_SECRET;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {DETERMINISTIC_CLOCK, RECORDING_WEBHOOKS, TEST_OPERATOR, TEST_SECRET})
class ArenaJourneyTest {
    private static final int WEAPON_COOLDOWN_TICKS = 4;
    private static final int SPAM_FRAMES = 5;
    private static final float TELEPORT_DISTANCE = 950f;

    @LocalServerPort
    private int port;

    @Autowired
    private AuthoritativeArenaGovernor arenaGovernor;

    @Autowired
    private SocialGraphGovernor socialGovernor;

    @Test
    void scriptedCheaterCannotBypassRulesAndIsQuarantinedThenReviewed() {
        ApiClient api = new ApiClient(port);
        Journey journey = new Journey(api);
        Journey.Partner partner = journey.registerActivePartner();
        String gameId = Journey.uniqueGameId();
        journey.publishFirstRelease(journey.registerDeveloper(), gameId);
        Journey.Player cheater = journey.registerPortalPlayer("Script Kiddie");
        Journey.Player victim = journey.embedPlayer(partner, "arcade-user-victim", gameId, Journey.FIRST_VERSION);
        String matchId = journey.matchmake(gameId, cheater, victim);

        float victimStartX = journey.findOpponentX(matchId, cheater, victim);
        Map<String, Object> spoofed = Journey.intent(0, 5f, 0f, Map.of("playerId", victim.playerId(), "sessionId", "stolen"));
        assertEquals(202, api.post("/api/v1/matches/" + matchId + "/intents", spoofed, cheater.auth()).status());
        tick(matchId, 1);
        assertEquals(victimStartX, journey.findOpponentX(matchId, cheater, victim));

        for (int frame = 1; frame <= SPAM_FRAMES; frame++) {
            var queued = journey.fireAt(matchId, cheater, victim);
            assertEquals(202, queued.status(), queued.body().toString());
            assertEquals(frame, queued.body().path("queueDepth").asInt());
        }
        tick(matchId, SPAM_FRAMES);
        int victimHealth = journey.viewOf(matchId, victim).path("self").path("healthPoints").asInt();
        assertEquals(100 - 2 * 25, victimHealth, "only two shots fit in five server ticks with a four-tick cooldown");

        JsonNode watchCase = api.get("/api/v1/players/me/verdicts", cheater.auth()).body().get(0);
        assertEquals("Watch", watchCase.path("stage").asString());

        var outsider = journey.registerPortalPlayer("Outsider");
        var outsiderIntent = api.post("/api/v1/matches/" + matchId + "/intents", Journey.intent(0, 1f, 0f, Map.of()), outsider.auth());
        assertEquals(422, outsiderIntent.status());
        assertEquals("ROSTER_MEMBERSHIP", outsiderIntent.text("ruleId"));

        var teleport = journey.move(matchId, cheater, TELEPORT_DISTANCE);
        assertEquals(422, teleport.status());
        assertEquals("MOVEMENT_SPEED_LIMIT", teleport.text("ruleId"));
        assertEquals("FIELD", teleport.text("level"));
        assertEquals("ActiveSimulation", journey.viewOf(matchId, cheater).path("state").asString());

        assertEquals(422, journey.move(matchId, cheater, TELEPORT_DISTANCE).status());
        var operatorView = api.get("/api/v1/operator/matches/" + matchId, Journey.operator()).body();
        assertEquals("QuarantinedVoid", operatorView.path("state").asString());
        assertEquals("REPEATED_CONSTRAINT_VIOLATIONS", operatorView.path("evidence").path("violationCode").asString());

        var afterQuarantine = journey.move(matchId, cheater, 1f);
        assertEquals(409, afterQuarantine.status());
        assertEquals("MATCH_STATE", afterQuarantine.text("ruleId"));

        JsonNode quarantineCase = findCase(api.get("/api/v1/operator/quarantines", Journey.operator()).body(), cheater.playerId());
        assertTrue(quarantineCase.path("evidence").size() >= 5);
        String verdictId = quarantineCase.path("verdictId").asString();

        var appeal = api.post("/api/v1/players/me/verdicts/" + verdictId + "/appeal", null, cheater.auth());
        assertTrue(appeal.body().path("isAppealRequested").asBoolean());
        assertEquals(403, api.post("/api/v1/players/me/verdicts/" + verdictId + "/appeal", null, victim.auth()).status());

        var upheld = api.post("/api/v1/operator/verdicts/" + verdictId + "/uphold", Map.of("note", "cooldown spam plus teleport"), Journey.operator());
        assertEquals("Upheld", upheld.text("stage"));
        assertEquals("Restricted", api.get("/api/v1/players/me", cheater.auth()).text("standing"));
        var requeue = api.post("/api/v1/matchmaking/tickets", Map.of("gameId", gameId, "clientVersion", Journey.FIRST_VERSION), cheater.auth());
        assertEquals(409, requeue.status());
        assertEquals("PLAYER_STANDING", requeue.text("ruleId"));
        assertTrue(socialGovernor.collusionWeightBetween(PlayerId.of(cheater.playerId()), PlayerId.of(victim.playerId())) > 0f);

        List<String> matchIntents = api.get("/api/v1/operator/transitions?resource=MATCH&id=" + matchId, Journey.operator()).body()
            .valueStream().map(transition -> transition.path("intent").asString()).toList();
        assertTrue(matchIntents.containsAll(List.of("createLobby", "joinLobby", "lockRosterAndSeed", "advanceTick", "flagIntegrityBreach")));
        assertFalse(matchIntents.contains("concludeMatch"));
    }

    @Test
    void legitimateMatchStreamsViewsAndSettlesWithComputedRewardsAndRoyalties() {
        ApiClient api = new ApiClient(port);
        Journey journey = new Journey(api);
        Journey.Partner partner = journey.registerActivePartner();
        String gameId = Journey.uniqueGameId();
        journey.publishFirstRelease(journey.registerDeveloper(), gameId);
        Journey.Player federated = journey.embedPlayer(partner, "arcade-user-winner", gameId, Journey.FIRST_VERSION);
        Journey.Player direct = journey.registerPortalPlayer("Portal Regular");
        String matchId = journey.matchmake(gameId, direct, federated);

        CompletionException wrongOrigin = assertThrows(CompletionException.class,
            () -> ArenaSocketClient.connect(port, matchId, federated.token(), "https://evil.example"));
        assertTrue(wrongOrigin.getMessage().contains("403") || wrongOrigin.getCause() != null);

        try (ArenaSocketClient socket = ArenaSocketClient.connect(port, matchId, federated.token(), Journey.PARTNER_ORIGIN)) {
            socket.sendBinary(BinaryIntentCodec.encode(new RawIntentFrame(0L, 1f, 0f, 0f, 10f, 0f, false, null, null, null, null)));
            assertEquals(1, socket.awaitMessage("queued").path("queueDepth").asInt());
            socket.sendJson(Journey.intent(0, 999f, 0f, Map.of()));
            assertEquals("MOVEMENT_SPEED_LIMIT", socket.awaitMessage("rejection").path("ruleId").asString());
            tick(matchId, 1);
            JsonNode pushed = socket.awaitMessage("view");
            assertEquals(1, pushed.path("serverTick").asLong());
            assertEquals(10f, pushed.path("self").path("aimYawDegrees").floatValue());
        }

        int shotsToEliminate = 4;
        for (int shot = 1; shot <= shotsToEliminate; shot++) {
            assertEquals(202, journey.fireAt(matchId, federated, direct).status());
            tick(matchId, shot == shotsToEliminate ? 1 : WEAPON_COOLDOWN_TICKS);
        }

        JsonNode settled = journey.viewOf(matchId, federated);
        assertEquals("Settled", settled.path("state").asString());
        JsonNode winner = settled.path("outcome").get(0);
        assertEquals(federated.playerId(), winner.path("playerId").asString());
        assertEquals(50 + 100 + 150, winner.path("rewardUnits").asLong());
        assertEquals(50, settled.path("outcome").get(1).path("rewardUnits").asLong());

        JsonNode inventory = api.get("/api/v1/players/me/inventory", federated.auth()).body();
        assertEquals(100 + 300, inventory.path("currencyUnits").asLong());
        assertEquals(1, inventory.path("items").path("trophy-" + gameId).asLong());

        JsonNode royalties = api.get("/api/v1/partners/" + partner.tenantId() + "/royalties", partner.auth()).body();
        assertEquals(45, royalties.path("totalRoyaltyUnits").asLong());
        assertEquals(matchId, royalties.path("entries").get(0).path("matchId").asString());
    }

    @Test
    void playersTradeThroughEscrow() {
        ApiClient api = new ApiClient(port);
        Journey journey = new Journey(api);
        Journey.Player seller = journey.registerPortalPlayer("Seller Sam");
        Journey.Player buyer = journey.registerPortalPlayer("Buyer Bea");

        var overreach = api.post("/api/v1/trades", Map.of("counterpartyId", buyer.playerId(),
            "offered", Map.of("currencyUnits", 5_000)), seller.auth());
        assertEquals(422, overreach.status());
        assertEquals("TRADE_FUNDS", overreach.text("ruleId"));

        var trade = api.post("/api/v1/trades", Map.of(
            "counterpartyId", buyer.playerId(),
            "offered", Map.of("items", Map.of("starter-blaster", 1)),
            "requested", Map.of("currencyUnits", 40)), seller.auth());
        assertEquals(201, trade.status(), trade.body().toString());
        String tradeId = trade.text("tradeId");
        assertEquals(tradeId, api.get("/api/v1/players/me/inventory", seller.auth()).text("escrowTradeId"));
        assertEquals(403, api.post("/api/v1/trades/" + tradeId + "/accept", null, seller.auth()).status());

        assertEquals("Settled", api.post("/api/v1/trades/" + tradeId + "/accept", null, buyer.auth()).text("state"));
        JsonNode sellerInventory = api.get("/api/v1/players/me/inventory", seller.auth()).body();
        JsonNode buyerInventory = api.get("/api/v1/players/me/inventory", buyer.auth()).body();
        assertEquals(140, sellerInventory.path("currencyUnits").asLong());
        assertTrue(sellerInventory.path("items").path("starter-blaster").isMissingNode());
        assertEquals(60, buyerInventory.path("currencyUnits").asLong());
        assertEquals(2, buyerInventory.path("items").path("starter-blaster").asLong());
        assertEquals(409, api.post("/api/v1/trades/" + tradeId + "/cancel", null, buyer.auth()).status());
    }

    @Test
    void requestsWithoutCapabilitiesAreRejectedWithTypedProblems() {
        ApiClient api = new ApiClient(port);
        var anonymous = api.get("/api/v1/players/me/inventory");
        assertEquals(401, anonymous.status());
        assertEquals("CAPABILITY_MISSING", anonymous.text("ruleId"));
        assertEquals("AUTHORIZATION", anonymous.text("level"));

        var forged = api.get("/api/v1/players/me/inventory", ApiClient.bearer("forged.token"));
        assertEquals(401, forged.status());
        assertEquals("CREDENTIAL_INVALID", forged.text("ruleId"));

        var wrongOperator = api.get("/api/v1/operator/quarantines", ApiClient.header("X-Operator-Key", "not-the-operator-key"));
        assertEquals(401, wrongOperator.status());

        var weakPassword = api.post("/api/v1/players", Map.of("displayName", "Weak", "password", "short", "region", Journey.REGION));
        assertEquals(422, weakPassword.status());
        assertEquals("PASSWORD_STRENGTH", weakPassword.text("ruleId"));

        assertTrue(api.get("/api/v1/rules").body().toString().contains("REWARD_CONSERVATION"));
    }

    private void tick(String matchId, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            arenaGovernor.advanceTick(MatchId.of(matchId), AuthoritativeArenaGovernor.TICK_CLOCK);
        }
    }

    private static JsonNode findCase(JsonNode cases, String suspectId) {
        for (JsonNode verdictCase : cases) {
            if (verdictCase.path("suspectId").asString().equals(suspectId)) {
                return verdictCase;
            }
        }
        throw new AssertionError("no quarantine case for " + suspectId);
    }
}
