// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain;

import com.keystone.domain.anticheat.AnomalyScore;
import com.keystone.domain.anticheat.CheatEvidence;
import com.keystone.domain.anticheat.VerdictCase;
import com.keystone.domain.arena.MatchSessionResource;
import com.keystone.domain.arena.ServerTick;
import com.keystone.domain.asset.AssetSlot;
import com.keystone.domain.asset.AssetTier;
import com.keystone.domain.asset.BlobContent;
import com.keystone.domain.asset.BlobCoordinate;
import com.keystone.domain.asset.ClientScriptAsset;
import com.keystone.domain.asset.GameBundleManifest;
import com.keystone.domain.asset.GameBundleResource;
import com.keystone.domain.asset.ReleaseSignature;
import com.keystone.domain.asset.Rollout;
import com.keystone.domain.asset.SemVer;
import com.keystone.domain.capability.CredentialFingerprint;
import com.keystone.domain.economy.LedgerUnits;
import com.keystone.domain.economy.TradeOffer;
import com.keystone.domain.economy.TradeResource;
import com.keystone.domain.economy.ItemLedger;
import com.keystone.domain.federation.PartnerOriginDomain;
import com.keystone.domain.federation.PartnerSiteResource;
import com.keystone.domain.federation.TenantCustomizationSpec;
import com.keystone.domain.federation.WebhookSigningKey;
import com.keystone.domain.identity.AssetId;
import com.keystone.domain.identity.BundleId;
import com.keystone.domain.identity.DisplayName;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.OperatorId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.RulesetId;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.ruleset.GameRuleset;
import com.keystone.domain.social.MatchmakingTicket;
import com.keystone.domain.social.PlayerGraphResource;
import com.keystone.domain.social.Region;
import com.keystone.domain.social.SkillRating;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.keystone.domain.FieldConstraintTest.assertViolates;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LifecycleStateMachineTest {
    private static final Instant NOW = Instant.parse("2026-11-25T00:00:00Z");
    private static final PlayerId FIRST = PlayerId.of("first");
    private static final PlayerId SECOND = PlayerId.of("second");

    @Test
    void matchLifecycleOnlyAllowsDeclaredTransitions() {
        var lobby = new MatchSessionResource.LobbyForming(MatchId.of("m1"), GameId.of("g1"), TestRulesets.standard(),
            Map.of(FIRST, PlayerOrigin.DIRECT_PORTAL), NOW);
        assertViolates(RuleId.ROSTER_SIZE, () -> lobby.lockRosterAndSeed(1L, NOW));
        var active = lobby.join(SECOND, PlayerOrigin.DIRECT_PORTAL).lockRosterAndSeed(1L, NOW);
        var quarantined = active.flagIntegrityBreach(evidence(), NOW);
        var settled = active.concludeMatch(NOW);

        for (MatchSessionResource terminal : List.<MatchSessionResource>of(quarantined, settled, lobby)) {
            assertViolates(RuleId.MATCH_STATE, () -> { throw terminal.illegalTransition("advance"); });
        }
        assertInstanceOf(MatchSessionResource.QuarantinedVoid.class, quarantined);
        assertInstanceOf(MatchSessionResource.Settled.class, settled);
        assertViolates(RuleId.ROSTER_MEMBERSHIP, () -> active.requireRostered(PlayerId.of("stranger")));
    }

    @Test
    void releaseLifecycleIsStagedSignedLiveRetiredInOrder() {
        GameBundleResource staged = GameBundleResource.stage(manifest(), RulesetId.of("r1"), NOW);
        ReleaseSignature signature = new ReleaseSignature("sig");
        assertViolates(RuleId.RELEASE_STATE, () -> staged.goLive(Rollout.ALL_PARTNERS, NOW));
        assertViolates(RuleId.RELEASE_STATE, () -> staged.retire(Optional.empty(), NOW));
        assertTrue(!staged.isDownloadable());

        GameBundleResource published = staged.sign(signature, NOW);
        assertViolates(RuleId.RELEASE_STATE, () -> published.sign(signature, NOW));
        assertViolates(RuleId.RELEASE_STATE, () -> published.retire(Optional.empty(), NOW));

        TenantId pilot = TenantId.of("pilot");
        GameBundleResource live = published.goLive(new Rollout.SelectedPartners(Set.of(pilot)), NOW);
        assertTrue(live.isLiveFor(PlayerOrigin.viaPartner(pilot)));
        assertTrue(!live.isLiveFor(PlayerOrigin.viaPartner(TenantId.of("other"))));
        assertTrue(live.goLive(Rollout.ALL_PARTNERS, NOW).isLiveFor(PlayerOrigin.viaPartner(TenantId.of("other"))));

        GameBundleResource retired = live.retire(Optional.empty(), NOW);
        assertViolates(RuleId.RELEASE_STATE, () -> retired.sign(signature, NOW));
        assertViolates(RuleId.RELEASE_STATE, () -> retired.goLive(Rollout.ALL_PARTNERS, NOW));
        assertViolates(RuleId.RELEASE_STATE, () -> retired.retire(Optional.empty(), NOW));
        assertTrue(!retired.isDownloadable() && !retired.isLiveFor(PlayerOrigin.DIRECT_PORTAL));
    }

    @Test
    void rulesetsMustBeApprovedBeforeBindingAndStayBound() {
        var draft = GameRuleset.draft(RulesetId.of("r1"), GameId.of("g1"), 1, TestRulesets.limits(List.of()), NOW);
        assertViolates(RuleId.RULESET_STATE, () -> GameRuleset.bindToRelease(draft, BundleId.of("b1"), NOW));
        assertViolates(RuleId.RULESET_STATE, () -> GameRuleset.requireApproved(draft));
        var bound = GameRuleset.bindToRelease(draft.approve(NOW), BundleId.of("b1"), NOW);
        assertEquals(Set.of(BundleId.of("b1"), BundleId.of("b2")), GameRuleset.bindToRelease(bound, BundleId.of("b2"), NOW).boundReleases());
    }

    @Test
    void partnerStandingFollowsPendingActiveSuspendedOffboarded() {
        PartnerSiteResource pending = PartnerSiteResource.apply(TenantId.of("t1"), new DisplayName("Arcade"),
            PartnerOriginDomain.of("https://arcade.example"), new CredentialFingerprint("0".repeat(64)), Optional.empty(),
            new WebhookSigningKey("k".repeat(40)), NOW);
        assertViolates(RuleId.PARTNER_STATE, () -> pending.suspend("x", NOW));
        assertViolates(RuleId.PARTNER_STATE, () -> pending.applyCustomization(TenantCustomizationSpec.defaults(), NOW));
        PartnerSiteResource active = pending.activate(NOW);
        assertViolates(RuleId.PARTNER_STATE, () -> active.activate(NOW));
        assertViolates(RuleId.PARTNER_STATE, () -> active.offboard(NOW));
        PartnerSiteResource suspended = active.suspend("abuse", NOW);
        assertViolates(RuleId.PARTNER_STATE, () -> suspended.applyCustomization(TenantCustomizationSpec.defaults(), NOW));
        assertTrue(suspended.activate(NOW).isActive());
        PartnerSiteResource offboarded = suspended.offboard(NOW);
        for (var transition : List.<Runnable>of(() -> offboarded.activate(NOW), () -> offboarded.suspend("x", NOW),
            () -> offboarded.offboard(NOW), () -> offboarded.rotateApiKey(new CredentialFingerprint("1".repeat(64))))) {
            assertViolates(RuleId.PARTNER_STATE, transition::run);
        }
    }

    @Test
    void verdictsMoveFromWatchToQuarantineToOperatorReview() {
        VerdictCase watch = VerdictCase.open(FIRST, MatchId.of("m1"), evidence(), NOW);
        OperatorId reviewer = OperatorId.of("ops");
        assertViolates(RuleId.VERDICT_STATE, () -> watch.uphold(reviewer, "n", NOW));
        assertViolates(RuleId.VERDICT_STATE, () -> watch.requestAppeal());
        VerdictCase quarantined = watch.addEvidence(evidence()).escalateToQuarantine(NOW).requestAppeal();
        assertEquals(2, quarantined.evidence().size());
        VerdictCase upheld = quarantined.uphold(reviewer, "confirmed", NOW);
        VerdictCase overturned = quarantined.overturn(reviewer, "false positive", NOW);
        for (VerdictCase closed : List.of(upheld, overturned)) {
            assertViolates(RuleId.VERDICT_STATE, () -> closed.uphold(reviewer, "again", NOW));
            assertViolates(RuleId.VERDICT_STATE, () -> closed.overturn(reviewer, "again", NOW));
            assertViolates(RuleId.VERDICT_STATE, () -> closed.escalateToQuarantine(NOW));
            assertViolates(RuleId.VERDICT_STATE, () -> closed.addEvidence(evidence()));
        }
    }

    @Test
    void tradesTicketsAndStandingRejectRepeatedTerminalTransitions() {
        TradeResource trade = TradeResource.open(FIRST, SECOND, new TradeOffer(new LedgerUnits(5), ItemLedger.EMPTY), TradeOffer.NOTHING, NOW);
        TradeResource settled = trade.complete(NOW);
        TradeResource cancelled = trade.cancel(FIRST, NOW);
        for (TradeResource closed : List.of(settled, cancelled)) {
            assertViolates(RuleId.TRADE_STATE, () -> closed.complete(NOW));
            assertViolates(RuleId.TRADE_STATE, () -> closed.cancel(FIRST, NOW));
        }
        assertViolates(RuleId.TRADE_PARTIES_DISTINCT, () -> TradeResource.open(FIRST, FIRST, TradeOffer.NOTHING, new TradeOffer(new LedgerUnits(1), ItemLedger.EMPTY), NOW));

        PlayerGraphResource player = PlayerGraphResource.newcomer(FIRST, SkillRating.NEWCOMER, new Region("ap-south-1"));
        MatchmakingTicket ticket = MatchmakingTicket.enqueue(player, GameId.of("g1"), PlayerOrigin.DIRECT_PORTAL, NOW);
        MatchmakingTicket matched = ticket.matchInto(MatchId.of("m1"), NOW);
        assertViolates(RuleId.TICKET_STATE, () -> matched.cancel(NOW));
        assertViolates(RuleId.TICKET_STATE, () -> ticket.cancel(NOW).matchInto(MatchId.of("m2"), NOW));

        assertViolates(RuleId.PLAYER_STANDING, player::reinstate);
        PlayerGraphResource restricted = player.restrict("verdict", NOW);
        assertViolates(RuleId.PLAYER_STANDING, restricted::requireActive);
        PlayerGraphResource banned = restricted.ban("repeat", NOW);
        assertViolates(RuleId.PLAYER_STANDING, () -> banned.ban("again", NOW));
        assertViolates(RuleId.PLAYER_STANDING, banned::reinstate);
        assertViolates(RuleId.PLAYER_STANDING, () -> banned.restrict("x", NOW));
    }

    private static CheatEvidence evidence() {
        return new CheatEvidence(FIRST, "TEST", new AnomalyScore(0.9f), ServerTick.ZERO, "detail", NOW);
    }

    private static GameBundleManifest manifest() {
        BlobContent content = BlobContent.copyOf("export const x = 1;".getBytes());
        ClientScriptAsset core = new ClientScriptAsset(AssetId.of("core"), AssetSlot.CORE_PHYSICS_ENGINE, AssetTier.LIGHTWEIGHT,
            new BlobCoordinate("bucket", "core.js"), content.sizeBytes(), content.sha256(), content.subresourceIntegrity(), Set.of());
        return GameBundleManifest.partition(BundleId.of("b1"), GameId.of("g1"), new SemVer(1, 0, 0), Set.of(core));
    }
}
