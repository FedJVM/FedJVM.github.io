// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.api;

import com.keystone.TestProperties;
import tools.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.keystone.api.ApiClient.bearer;
import static com.keystone.api.ApiClient.header;
import static org.junit.jupiter.api.Assertions.assertEquals;

final class Journey {
    static final String PARTNER_ORIGIN = "https://arcade-partner.example";
    static final String REGION = "ap-south-1";
    static final String FIRST_VERSION = "2.4.1";

    record Partner(String tenantId, String apiKey, String webhookKey) {
        String[] auth() {
            return header("X-Partner-Key", apiKey);
        }
    }

    record Developer(String developerId, String apiKey) {
        String[] auth() {
            return header("X-Developer-Key", apiKey);
        }
    }

    record Player(String playerId, String token) {
        String[] auth() {
            return bearer(token);
        }
    }

    record Release(String bundleId, String rulesetId) {}

    private final ApiClient api;

    Journey(ApiClient api) {
        this.api = api;
    }

    static String[] operator() {
        return header("X-Operator-Key", TestProperties.OPERATOR_KEY);
    }

    static String uniqueGameId() {
        return "arena-" + UUID.randomUUID().toString().substring(0, 8);
    }

    Partner registerActivePartner() {
        var registration = api.post("/api/v1/partners", Map.of(
            "partnerName", "Arcade Partner Community",
            "origin", PARTNER_ORIGIN,
            "webhookUri", PARTNER_ORIGIN + "/webhooks/keystone"));
        assertEquals(201, registration.status(), registration.body().toString());
        Partner partner = new Partner(registration.text("tenantId"), registration.text("apiKey"), registration.text("webhookSigningKey"));
        assertEquals(200, api.post("/api/v1/operator/partners/" + partner.tenantId() + "/activate", null, operator()).status());
        return partner;
    }

    Developer registerDeveloper() {
        var registration = api.post("/api/v1/developers", Map.of("displayName", "Nebula Studio"));
        assertEquals(201, registration.status(), registration.body().toString());
        return new Developer(registration.text("developerId"), registration.text("apiKey"));
    }

    String registerGameWithApprovedRuleset(Developer developer, String gameId) {
        assertEquals(201, api.post("/api/v1/games", Map.of("gameId", gameId, "title", "Cyber Arena Prime"), developer.auth()).status());
        var ruleset = api.post("/api/v1/games/" + gameId + "/rulesets", Map.of(), developer.auth());
        assertEquals(201, ruleset.status(), ruleset.body().toString());
        String rulesetId = ruleset.text("rulesetId");
        var approved = api.post("/api/v1/games/" + gameId + "/rulesets/" + rulesetId + "/approve", null, developer.auth());
        assertEquals("Approved", approved.text("stage"));
        return rulesetId;
    }

    Release stageRelease(Developer developer, String gameId, String rulesetId, String version) {
        var staged = api.post("/api/v1/games/" + gameId + "/releases", Map.of(
            "version", version,
            "rulesetId", rulesetId,
            "assets", List.of(
                asset("core-physics-loop", "CORE_PHYSICS_ENGINE", "LITE", "export function step(dt) { return dt; }", List.of()),
                asset("lite-hud-atlas", "HUD_ICON_ATLAS", "LITE", "export const HUD = ['crosshair'];", List.of("core-physics-loop")),
                asset("full-cinematic-audio", "LOBBY_AUDIO_LOOP", "FULL", "export const AUDIO = new Uint8Array(4096);", List.of("core-physics-loop")))),
            developer.auth());
        assertEquals(201, staged.status(), staged.body().toString());
        assertEquals("Staged", staged.text("state"));
        return new Release(staged.text("bundleId"), rulesetId);
    }

    Release publishRelease(Developer developer, String gameId, String rulesetId, String version) {
        Release release = stageRelease(developer, gameId, rulesetId, version);
        String releasePath = "/api/v1/games/" + gameId + "/releases/" + release.bundleId();
        assertEquals("Published", api.post(releasePath + "/sign", null, developer.auth()).text("state"));
        assertEquals("FederatedLive", api.post(releasePath + "/go-live", null, developer.auth()).text("state"));
        return release;
    }

    String publishFirstRelease(Developer developer, String gameId) {
        String rulesetId = registerGameWithApprovedRuleset(developer, gameId);
        publishRelease(developer, gameId, rulesetId, FIRST_VERSION);
        return rulesetId;
    }

    Player registerPortalPlayer(String displayName) {
        var session = api.post("/api/v1/players", Map.of("displayName", displayName, "password", "correct-horse-battery", "region", REGION));
        assertEquals(201, session.status(), session.body().toString());
        return new Player(session.text("playerId"), session.text("sessionToken"));
    }

    Player embedPlayer(Partner partner, String externalUserId, String gameId, String clientVersion) {
        var embed = api.post("/api/v1/federation/embed-sessions", Map.of(
            "externalUserId", externalUserId, "gameId", gameId, "clientVersion", clientVersion, "region", REGION), partner.auth());
        assertEquals(201, embed.status(), embed.body().toString());
        JsonNode session = embed.body().path("session");
        return new Player(session.path("playerId").asString(), session.path("sessionToken").asString());
    }

    String matchmake(String gameId, Player first, Player second) {
        var firstTicket = api.post("/api/v1/matchmaking/tickets", Map.of("gameId", gameId, "clientVersion", FIRST_VERSION), first.auth());
        assertEquals("Queued", firstTicket.text("state"), firstTicket.body().toString());
        var secondTicket = api.post("/api/v1/matchmaking/tickets", Map.of("gameId", gameId, "clientVersion", FIRST_VERSION), second.auth());
        assertEquals("Matched", secondTicket.text("state"), secondTicket.body().toString());
        var firstTicketNow = api.get("/api/v1/matchmaking/tickets/" + firstTicket.text("ticketId"), first.auth());
        assertEquals(secondTicket.text("matchId"), firstTicketNow.text("matchId"));
        return secondTicket.text("matchId");
    }

    JsonNode viewOf(String matchId, Player player) {
        var view = api.get("/api/v1/matches/" + matchId + "/view", player.auth());
        assertEquals(200, view.status(), view.body().toString());
        return view.body();
    }

    ApiClient.ApiResponse fireAt(String matchId, Player shooter, Player target) {
        JsonNode view = viewOf(matchId, shooter);
        JsonNode self = view.path("self");
        JsonNode opponent = findOpponent(view, target.playerId());
        return api.post("/api/v1/matches/" + matchId + "/intents", intent(view.path("serverTick").asLong(), 0f, 0f,
            Map.of(
                "firesWeapon", true,
                "targetPlayerId", target.playerId(),
                "rayDirectionX", opponent.path("x").floatValue() - self.path("x").floatValue(),
                "rayDirectionY", opponent.path("y").floatValue() - self.path("y").floatValue(),
                "rayDirectionZ", opponent.path("z").floatValue() - self.path("z").floatValue())), shooter.auth());
    }

    float findOpponentX(String matchId, Player viewer, Player opponent) {
        return findOpponent(viewOf(matchId, viewer), opponent.playerId()).path("x").floatValue();
    }

    ApiClient.ApiResponse move(String matchId, Player player, float dx) {
        long tick = viewOf(matchId, player).path("serverTick").asLong();
        return api.post("/api/v1/matches/" + matchId + "/intents", intent(tick, dx, 0f, Map.of()), player.auth());
    }

    static Map<String, Object> intent(long clientViewTick, float dx, float aimYawDegrees, Map<String, Object> extras) {
        Map<String, Object> frame = new LinkedHashMap<>();
        frame.put("clientViewTick", clientViewTick);
        frame.put("dx", dx);
        frame.put("dy", 0f);
        frame.put("dz", 0f);
        frame.put("aimYawDegrees", aimYawDegrees);
        frame.put("aimPitchDegrees", 0f);
        frame.put("firesWeapon", false);
        frame.putAll(extras);
        return frame;
    }

    static JsonNode findOpponent(JsonNode view, String playerId) {
        for (JsonNode opponent : view.path("visibleOpponents")) {
            if (opponent.path("playerId").asString().equals(playerId)) {
                return opponent;
            }
        }
        throw new AssertionError(playerId + " is not visible in " + view);
    }

    private static Map<String, Object> asset(String assetId, String slot, String tier, String source, List<String> dependencies) {
        Map<String, Object> asset = new HashMap<>();
        asset.put("assetId", assetId);
        asset.put("slot", slot);
        asset.put("tier", tier);
        asset.put("contentBase64", Base64.getEncoder().encodeToString(source.getBytes(StandardCharsets.UTF_8)));
        asset.put("dependencies", dependencies);
        return asset;
    }
}
