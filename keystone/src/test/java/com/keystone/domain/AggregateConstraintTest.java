// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain;

import com.keystone.domain.arena.BoundingHitbox;
import com.keystone.domain.arena.HitRegistrationClaim;
import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.arena.RayHitboxIntersection;
import com.keystone.domain.arena.RaycastVector;
import com.keystone.domain.arena.ServerTick;
import com.keystone.domain.asset.AssetSlot;
import com.keystone.domain.asset.AssetTier;
import com.keystone.domain.asset.BlobContent;
import com.keystone.domain.asset.BlobCoordinate;
import com.keystone.domain.asset.ClientScriptAsset;
import com.keystone.domain.asset.GameBundleManifest;
import com.keystone.domain.asset.SemVer;
import com.keystone.domain.economy.ItemLedger;
import com.keystone.domain.economy.LedgerUnits;
import com.keystone.domain.economy.InventoryResource;
import com.keystone.domain.economy.TradeOffer;
import com.keystone.domain.federation.ResourceQuotaByteLimit;
import com.keystone.domain.federation.RuleModifiers;
import com.keystone.domain.federation.TenantCustomizationSpec;
import com.keystone.domain.identity.AssetId;
import com.keystone.domain.identity.BundleId;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.RulesetId;
import com.keystone.domain.identity.TradeId;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.ruleset.MatchFormat;
import com.keystone.domain.ruleset.MatchRules;
import com.keystone.domain.ruleset.RulesetLimits;
import com.keystone.domain.ruleset.TimingRules;
import com.keystone.domain.ruleset.WeaponRules;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static com.keystone.domain.FieldConstraintTest.assertViolates;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AggregateConstraintTest {
    private static final PlayerId ATTACKER = PlayerId.of("attacker");
    private static final PlayerId TARGET = PlayerId.of("target");
    private static final BoundingHitbox TARGET_BOX = new BoundingHitbox(10f, 0f, 0f, 1f, 1f, 1f);
    private static final RaycastVector DIRECT_RAY = new RaycastVector(0f, 0f, 0f, 1f, 0f, 0f, 100f);

    @Test
    void hitClaimsMustFallInsideTheRewindWindowHitGeometryAndAvoidWalls() {
        HitRegistrationClaim valid = claim(100, 108, DIRECT_RAY, List.of());
        assertEquals(100L, valid.clientViewTick().tick());
        assertViolates(RuleId.REWIND_WINDOW, () -> claim(80, 108, DIRECT_RAY, List.of()));
        assertViolates(RuleId.REWIND_WINDOW, () -> claim(110, 108, DIRECT_RAY, List.of()));
        assertViolates(RuleId.SHOT_GEOMETRY, () -> claim(105, 108, new RaycastVector(0f, 0f, 0f, 0f, 1f, 0f, 100f), List.of()));
        BoundingHitbox wallBetween = new BoundingHitbox(5f, 0f, 0f, 0.5f, 3f, 3f);
        assertViolates(RuleId.SHOT_OCCLUDED, () -> claim(105, 108, DIRECT_RAY, List.of(wallBetween)));
        BoundingHitbox wallBehind = new BoundingHitbox(20f, 0f, 0f, 0.5f, 3f, 3f);
        assertEquals(TARGET, claim(105, 108, DIRECT_RAY, List.of(wallBehind)).target());
    }

    @Test
    void simdEntryDistancesAgreeWithScalarRaycasting() {
        Random random = new Random(7L);
        List<BoundingHitbox> boxes = new ArrayList<>();
        for (int index = 0; index < 101; index++) {
            boxes.add(new BoundingHitbox(random.nextFloat() * 200f - 100f, random.nextFloat() * 20f - 10f,
                random.nextFloat() * 200f - 100f, 0.5f + random.nextFloat() * 3f, 0.5f + random.nextFloat() * 3f, 0.5f + random.nextFloat() * 3f));
        }
        for (int sample = 0; sample < 50; sample++) {
            RaycastVector ray = new RaycastVector(0f, 0f, 0f, random.nextFloat() * 2f - 1f, random.nextFloat() * 0.2f - 0.1f,
                random.nextFloat() * 2f - 1f, 150f);
            float[] simdDistances = RayHitboxIntersection.entryDistancesSimd(ray, boxes);
            for (int index = 0; index < boxes.size(); index++) {
                assertEquals(RayHitboxIntersection.entryDistance(ray, boxes.get(index)), simdDistances[index], 1e-3f);
            }
        }
    }

    @Test
    void partnerCustomizationCannotTouchProtectedSlotsOrExceedQuota() {
        assertViolates(RuleId.PROTECTED_SLOT, () -> customization(Map.of(AssetSlot.CORE_PHYSICS_ENGINE, URI.create("https://evil.example/x.js")), Map.of(), 1024));
        assertViolates(RuleId.PROTECTED_SLOT, () -> customization(Map.of(AssetSlot.ANTICHEAT_CHALLENGE_MODULE, URI.create("https://evil.example/x.js")), Map.of(), 1024));
        assertViolates(RuleId.EXTERNAL_URI_SAFETY, () -> customization(Map.of(AssetSlot.CLAN_BANNER_SPRITE, URI.create("http://plain.example/b.png")), Map.of(), 1024));
        assertViolates(RuleId.OVERLAY_QUOTA, () -> customization(Map.of(), Map.of(), 200_000));
        assertViolates(RuleId.CSS_VARIABLE_FORMAT, () -> customization(Map.of(), Map.of("--bg", "red;}</style><script>"), 1024));
        assertViolates(RuleId.CSS_VARIABLE_FORMAT, () -> customization(Map.of(), Map.of("background", "red"), 1024));
    }

    @Test
    void lightweightBundlesMustBeDependencyCompleteSubsetsWithinBudget() {
        ClientScriptAsset core = asset("core", AssetTier.LIGHTWEIGHT, 1_000, Set.of());
        ClientScriptAsset hud = asset("hud", AssetTier.LIGHTWEIGHT, 1_000, Set.of("core"));
        ClientScriptAsset audio = asset("audio", AssetTier.FULL, 1_000, Set.of("core"));
        GameBundleManifest manifest = GameBundleManifest.partition(BundleId.of("b1"), GameId.of("g1"), new SemVer(1, 0, 0), Set.of(core, hud, audio));
        assertEquals(2, manifest.liteAssets().size());

        ClientScriptAsset orphanHud = asset("hud", AssetTier.LIGHTWEIGHT, 1_000, Set.of("full-only"));
        ClientScriptAsset fullOnly = asset("full-only", AssetTier.FULL, 1_000, Set.of());
        assertViolates(RuleId.DEPENDENCY_COMPLETE, () -> GameBundleManifest.partition(BundleId.of("b2"), GameId.of("g1"), new SemVer(1, 0, 1), Set.of(orphanHud, fullOnly)));
        ClientScriptAsset huge = asset("huge", AssetTier.LIGHTWEIGHT, 3L * 1024 * 1024, Set.of());
        assertViolates(RuleId.LITE_BUDGET, () -> GameBundleManifest.partition(BundleId.of("b3"), GameId.of("g1"), new SemVer(1, 0, 2), Set.of(huge)));
        assertViolates(RuleId.LITE_BUDGET, () -> manifest.requireLiteWithin(1_500));
    }

    @Test
    void rulesetLimitsMustBeMutuallyConsistentAndUnderPlatformCeilings() {
        assertViolates(RuleId.RULESET_CONSISTENCY, () -> new TimingRules(20, 16));
        assertViolates(RuleId.RULESET_LIMIT_RANGE, () -> new TimingRules(1_000, 16));
        assertViolates(RuleId.RULESET_CONSISTENCY, () -> new MatchFormat(6, 4, 300));
        assertViolates(RuleId.RULESET_LIMIT_RANGE, () -> new WeaponRules(0, 25, 12, 10, 500f));
        assertViolates(RuleId.RULESET_CONSISTENCY, () -> new RulesetLimits(
            TestRulesets.limits(List.of()).timing(), TestRulesets.limits(List.of()).movement(),
            new WeaponRules(4, 500, 12, 10, 500f), TestRulesets.limits(List.of()).vitality(),
            TestRulesets.limits(List.of()).format(), TestRulesets.limits(List.of()).partnerBounds(),
            TestRulesets.limits(List.of()).perception(), TestRulesets.limits(List.of()).rewards(),
            TestRulesets.limits(List.of()).layout()));
    }

    @Test
    void partnerModifiersAreClampedToTheRulesetsPartnerBounds() {
        var rules = MatchRules.from(
            RulesetId.of("r"), TestRulesets.limits(List.of()), Optional.of(new RuleModifiers(4.0f, 3_600)));
        assertEquals(2.0f, rules.gravityMultiplier());
        assertEquals(1_800, rules.matchDurationSeconds());
    }

    @Test
    void settledMatchesCannotMintRewardsTheRulesetDoesNotGrant() {
        var simulation = startMatch().concludeMatch(Instant.now());
        Map<PlayerId, LedgerUnits> inflated = new HashMap<>(simulation.rewardsByPlayer());
        inflated.put(ATTACKER, new LedgerUnits(1_000_000));
        assertViolates(RuleId.REWARD_CONSERVATION, () -> new MatchSessionResource.Settled(
            simulation.matchId(), simulation.gameId(), simulation.rules(), simulation.roster(), simulation.finalTick(),
            simulation.outcome(), inflated, Instant.now()));
        Map<PlayerId, LedgerUnits> missingPlayer = Map.of(ATTACKER, simulation.rewardsByPlayer().get(ATTACKER));
        assertViolates(RuleId.REWARD_CONSERVATION, () -> new MatchSessionResource.Settled(
            simulation.matchId(), simulation.gameId(), simulation.rules(), simulation.roster(), simulation.finalTick(),
            simulation.outcome(), missingPlayer, Instant.now()));
    }

    @Test
    void tradesRequireOwnershipAndAnUnlockedInventory() {
        InventoryResource inventory = InventoryResource.open(ATTACKER, ItemLedger.EMPTY, new LedgerUnits(10), PlayerOrigin.DIRECT_PORTAL);
        assertViolates(RuleId.TRADE_FUNDS, () -> inventory.lockForTrade(TradeId.of("t1"), new TradeOffer(new LedgerUnits(11), ItemLedger.EMPTY)));
        InventoryResource locked = inventory.lockForTrade(TradeId.of("t1"), new TradeOffer(new LedgerUnits(5), ItemLedger.EMPTY));
        assertTrue(locked.isEscrowLocked());
        assertViolates(RuleId.ESCROW_STATE, () -> locked.lockForTrade(TradeId.of("t2"), TradeOffer.NOTHING));
        assertViolates(RuleId.ESCROW_STATE, () -> locked.releaseEscrow(TradeId.of("t2")));
        assertFalse(locked.releaseEscrow(TradeId.of("t1")).isEscrowLocked());
    }

    static MatchSessionResource.ActiveSimulation startMatch() {
        return new MatchSessionResource.LobbyForming(MatchId.of("m1"), GameId.of("g1"), TestRulesets.standard(),
            Map.of(ATTACKER, PlayerOrigin.DIRECT_PORTAL, TARGET, PlayerOrigin.DIRECT_PORTAL), Instant.now())
            .lockRosterAndSeed(1L, Instant.now());
    }

    private static HitRegistrationClaim claim(long viewTick, long serverTick, RaycastVector ray, List<BoundingHitbox> walls) {
        return new HitRegistrationClaim(ATTACKER, TARGET, new ServerTick(viewTick), new ServerTick(serverTick),
            TestRulesets.MAX_REWIND_TICKS, TARGET_BOX, ray, walls);
    }

    private static TenantCustomizationSpec customization(Map<AssetSlot, URI> overrides, Map<String, String> css, long overlayBytes) {
        return new TenantCustomizationSpec(AssetTier.LIGHTWEIGHT, overrides, css, RuleModifiers.STANDARD,
            new ResourceQuotaByteLimit(100_000L), overlayBytes);
    }

    private static ClientScriptAsset asset(String id, AssetTier tier, long sizeBytes, Set<String> dependencies) {
        BlobContent content = BlobContent.copyOf(id.getBytes());
        return new ClientScriptAsset(AssetId.of(id), AssetSlot.HUD_ICON_ATLAS, tier, new BlobCoordinate("bucket", id),
            sizeBytes, content.sha256(), content.subresourceIntegrity(),
            dependencies.stream().map(AssetId::of).collect(Collectors.toSet()));
    }
}
