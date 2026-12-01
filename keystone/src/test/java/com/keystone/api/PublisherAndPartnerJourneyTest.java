// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.api;

import com.keystone.domain.federation.WebhookSigningKey;
import com.keystone.governor.federation.WebhookDispatcher;
import com.keystone.governor.federation.WebhookRequest;
import com.keystone.infrastructure.webhook.RecordingWebhookTransport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static com.keystone.TestProperties.DETERMINISTIC_CLOCK;
import static com.keystone.TestProperties.FAST_WEBHOOK_RETRY;
import static com.keystone.TestProperties.RECORDING_WEBHOOKS;
import static com.keystone.TestProperties.TEST_OPERATOR;
import static com.keystone.TestProperties.TEST_SECRET;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {DETERMINISTIC_CLOCK, RECORDING_WEBHOOKS, FAST_WEBHOOK_RETRY, TEST_OPERATOR, TEST_SECRET})
class PublisherAndPartnerJourneyTest {
    private static final long WEBHOOK_WAIT_MILLIS = 5_000;

    @LocalServerPort
    private int port;

    @Autowired
    private RecordingWebhookTransport webhooks;

    @Test
    void partnerOnboardsCustomizesAndReceivesSignedUpdates() throws Exception {
        ApiClient api = new ApiClient(port);
        Journey journey = new Journey(api);

        var pending = api.post("/api/v1/partners", Map.of("partnerName", "Pending Arcade", "origin", "https://pending.example"));
        String pendingTenant = pending.text("tenantId");
        String[] pendingAuth = ApiClient.header("X-Partner-Key", pending.text("apiKey"));
        var tooEarly = api.put("/api/v1/partners/" + pendingTenant + "/customization", customization(Map.of()), pendingAuth);
        assertEquals(409, tooEarly.status());
        assertEquals("PARTNER_STATE", tooEarly.text("ruleId"));

        Journey.Partner partner = journey.registerActivePartner();
        var customized = api.put("/api/v1/partners/" + partner.tenantId() + "/customization",
            customization(Map.of("CLAN_BANNER_SPRITE", "https://arcade-partner.example/banner.png")), partner.auth());
        assertEquals(200, customized.status(), customized.body().toString());
        assertEquals("#00ffcc", customized.body().path("customization").path("cssVariables").path("--ui-primary").asString());

        var protectedOverride = api.put("/api/v1/partners/" + partner.tenantId() + "/customization",
            customization(Map.of("CORE_PHYSICS_ENGINE", "https://evil.example/hack.js")), partner.auth());
        assertEquals(422, protectedOverride.status());
        assertEquals("PROTECTED_SLOT", protectedOverride.text("ruleId"));
        assertEquals("AGGREGATE", protectedOverride.text("level"));

        var otherTenant = api.get("/api/v1/partners/" + pendingTenant, partner.auth());
        assertEquals(403, otherTenant.status());
        assertEquals("CAPABILITY_SCOPE", otherTenant.text("ruleId"));

        Journey.Developer developer = journey.registerDeveloper();
        String gameId = Journey.uniqueGameId();
        journey.publishFirstRelease(developer, gameId);

        WebhookRequest delivery = awaitWebhookFor(partner);
        String timestamp = delivery.headers().get(WebhookDispatcher.SIGNATURE_HEADER).split(",")[0].substring(2);
        assertEquals(WebhookDispatcher.signature(Long.parseLong(timestamp), delivery.body(), new WebhookSigningKey(partner.webhookKey())),
            delivery.headers().get(WebhookDispatcher.SIGNATURE_HEADER));
        assertTrue(delivery.body().contains(gameId));

        var deliveries = api.get("/api/v1/partners/" + partner.tenantId() + "/webhook-deliveries", partner.auth());
        assertTrue(deliveries.body().toString().contains("DELIVERED") || deliveries.body().toString().contains("PENDING"));

        var adoption = api.get("/api/v1/games/" + gameId + "/releases/" + gameId + "-v2.4.1/adoption", developer.auth());
        assertTrue(toStrings(adoption.body().path("partnersOnThisVersion")).contains(partner.tenantId()));
    }

    @Test
    void playersDownloadVerifiedAssetsAndRetiredClientsMustHotSwap() throws Exception {
        ApiClient api = new ApiClient(port);
        Journey journey = new Journey(api);
        Journey.Partner partner = journey.registerActivePartner();
        Journey.Developer developer = journey.registerDeveloper();
        String gameId = Journey.uniqueGameId();
        String rulesetId = journey.publishFirstRelease(developer, gameId);

        var liteManifest = api.get("/api/v1/games/" + gameId + "/manifest?mode=LITE&tenant=" + partner.tenantId());
        assertEquals(200, liteManifest.status(), liteManifest.body().toString());
        assertEquals(2, liteManifest.body().path("assets").size());
        assertEquals(partner.tenantId(), liteManifest.body().path("theme").path("tenantId").asString());
        assertEquals(64, liteManifest.body().path("clientRules").path("tickRateHz").asInt());

        JsonNode coreAsset = liteManifest.body().path("assets").get(0);
        URI downloadUrl = URI.create(coreAsset.path("downloadUrl").asString());
        var download = api.get(downloadUrl.getRawPath() + "?" + downloadUrl.getRawQuery());
        assertEquals(200, download.status());
        byte[] digest = MessageDigest.getInstance("SHA-384").digest(download.rawBody());
        assertEquals(coreAsset.path("integrity").asString(), "sha384-" + Base64.getEncoder().encodeToString(digest));
        assertEquals(coreAsset.path("integrity").asString(), download.response().headers().firstValue("X-Subresource-Integrity").orElseThrow());

        var tampered = api.get(downloadUrl.getRawPath() + "?" + downloadUrl.getRawQuery().replaceAll("signature=[^&]+", "signature=forged"));
        assertEquals(403, tampered.status());
        assertEquals("DOWNLOAD_LINK_INVALID", tampered.text("ruleId"));

        var notNewer = api.post("/api/v1/games/" + gameId + "/releases", Map.of("version", "2.4.0", "rulesetId", rulesetId, "assets", List.of()), developer.auth());
        assertEquals(422, notNewer.status());

        Journey.Release staged = journey.stageRelease(developer, gameId, rulesetId, "2.5.0");
        var stagedManifest = api.get("/api/v1/games/" + gameId + "/manifest?mode=FULL");
        assertEquals(gameId + "-v2.4.1", stagedManifest.text("bundleId"));
        var goLiveUnsigned = api.post("/api/v1/games/" + gameId + "/releases/" + staged.bundleId() + "/go-live", null, developer.auth());
        assertEquals(409, goLiveUnsigned.status());
        assertEquals("RELEASE_STATE", goLiveUnsigned.text("ruleId"));
        api.post("/api/v1/games/" + gameId + "/releases/" + staged.bundleId() + "/sign", null, developer.auth());
        api.post("/api/v1/games/" + gameId + "/releases/" + staged.bundleId() + "/go-live", Map.of("tenantIds", List.of(partner.tenantId())), developer.auth());
        var retired = api.post("/api/v1/games/" + gameId + "/releases/" + gameId + "-v2.4.1/retire",
            Map.of("replacementBundleId", staged.bundleId()), developer.auth());
        assertEquals("Retired", retired.text("state"));

        var retiredEmbed = api.post("/api/v1/federation/embed-sessions", Map.of(
            "externalUserId", "arcade-user-retired", "gameId", gameId, "clientVersion", "2.4.1", "region", Journey.REGION), partner.auth());
        assertEquals(409, retiredEmbed.status());
        assertEquals("CLIENT_VERSION_RETIRED", retiredEmbed.text("ruleId"));
        assertTrue(retiredEmbed.text("detail").contains("2.5.0"));

        var retiredDownload = api.get(downloadUrl.getRawPath() + "?" + downloadUrl.getRawQuery());
        assertEquals(409, retiredDownload.status());

        Journey.Player federated = journey.embedPlayer(partner, "arcade-user-current", gameId, "2.5.0");
        assertTrue(federated.token().contains("."));
    }

    private WebhookRequest awaitWebhookFor(Journey.Partner partner) throws InterruptedException {
        long deadline = System.currentTimeMillis() + WEBHOOK_WAIT_MILLIS;
        while (System.currentTimeMillis() < deadline) {
            for (WebhookRequest request : webhooks.recordedRequests()) {
                if (request.uri().toString().startsWith(Journey.PARTNER_ORIGIN) && request.headers().containsKey(WebhookDispatcher.SIGNATURE_HEADER)) {
                    return request;
                }
            }
            Thread.sleep(20);
        }
        throw new AssertionError("no webhook delivered for " + partner.tenantId());
    }

    private static Map<String, Object> customization(Map<String, String> spriteOverrides) {
        return Map.of(
            "tier", "LITE",
            "spriteOverrides", spriteOverrides,
            "cssVariables", Map.of("--ui-primary", "#00ffcc", "--ui-surface", "#090a10"),
            "gravityMultiplier", 0.95,
            "matchDurationSeconds", 360,
            "estimatedOverlayBytes", 48_000);
    }

    private static List<String> toStrings(JsonNode array) {
        return array.valueStream().map(JsonNode::asString).toList();
    }
}
