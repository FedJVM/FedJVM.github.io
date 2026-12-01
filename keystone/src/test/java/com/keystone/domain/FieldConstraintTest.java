// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain;

import com.keystone.domain.anticheat.AnomalyScore;
import com.keystone.domain.anticheat.Embedding;
import com.keystone.domain.arena.Aim;
import com.keystone.domain.arena.MovementBudget;
import com.keystone.domain.arena.MovementDelta;
import com.keystone.domain.arena.ServerTick;
import com.keystone.domain.arena.Vector3;
import com.keystone.domain.asset.SemVer;
import com.keystone.domain.asset.SubresourceIntegrityHash;
import com.keystone.domain.economy.LedgerUnits;
import com.keystone.domain.federation.PartnerOriginDomain;
import com.keystone.domain.federation.RuleModifiers;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.rules.ConstraintLevel;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.social.Region;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.nio.charset.StandardCharsets;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FieldConstraintTest {
    private static final int SAMPLES = 2_000;
    private static final long SEED = 20261125L;
    private static final MovementBudget BUDGET = new MovementBudget(1.25f * 1000f / 64f);

    @Test
    void movementWithinBudgetIsRepresentableAndBeyondItIsNot() {
        Random random = new Random(SEED);
        for (int sample = 0; sample < SAMPLES; sample++) {
            Vector3 displacement = new Vector3(gaussian(random, 15f), gaussian(random, 15f), gaussian(random, 15f));
            if (displacement.length() <= BUDGET.maxUnitsPerTick()) {
                assertDoesNotThrow(() -> new MovementDelta(displacement, BUDGET));
            } else {
                assertViolates(RuleId.MOVEMENT_SPEED_LIMIT, () -> new MovementDelta(displacement, BUDGET));
            }
        }
        assertViolates(RuleId.MOVEMENT_SPEED_LIMIT, () -> new MovementDelta(new Vector3(950f, 0f, 0f), BUDGET));
        assertViolates(RuleId.FINITE_NUMBER, () -> new Vector3(Float.NaN, 0f, 0f));
        assertViolates(RuleId.FINITE_NUMBER, () -> new Vector3(0f, Float.POSITIVE_INFINITY, 0f));
    }

    @Test
    void ledgerUnitsNeverGoNegative() {
        Random random = new Random(SEED);
        for (int sample = 0; sample < SAMPLES; sample++) {
            long first = random.nextLong(1_000_000L);
            long second = random.nextLong(1_000_000L);
            LedgerUnits balance = new LedgerUnits(first);
            if (first >= second) {
                assertEquals(first - second, balance.subtract(new LedgerUnits(second)).amount());
            } else {
                assertViolates(RuleId.LEDGER_NON_NEGATIVE, () -> balance.subtract(new LedgerUnits(second)));
            }
        }
        assertViolates(RuleId.LEDGER_NON_NEGATIVE, () -> new LedgerUnits(-1L));
    }

    @Test
    void integrityHashesOnlyAcceptGenuineSha384Digests() {
        Random random = new Random(SEED);
        for (int sample = 0; sample < 200; sample++) {
            byte[] content = new byte[1 + random.nextInt(512)];
            random.nextBytes(content);
            SubresourceIntegrityHash hash = SubresourceIntegrityHash.compute(content);
            assertEquals(hash, new SubresourceIntegrityHash(hash.sha384()));
        }
        assertViolates(RuleId.SRI_FORMAT, () -> new SubresourceIntegrityHash("sha256-invalidprefix"));
        assertViolates(RuleId.SRI_FORMAT, () -> new SubresourceIntegrityHash("sha384-" + "!".repeat(64)));
        assertViolates(RuleId.SRI_FORMAT, () -> new SubresourceIntegrityHash("sha384-tooShort"));
    }

    @Test
    void partnerOriginsAreStrictHttpsRoots() {
        assertEquals("https://arcade-partner.example", PartnerOriginDomain.of("https://Arcade-Partner.example/").toString());
        for (String hostile : new String[]{
            "http://insecure.example", "https://*.wildcard.example", "https://partner.example/path",
            "https://user:pass@partner.example", "https://partner.example?x=1", "https://localhost", "not a uri"}) {
            assertViolates(RuleId.PARTNER_ORIGIN_FORMAT, () -> PartnerOriginDomain.of(hostile));
        }
    }

    @Test
    void typedIdentifiersRejectMalformedValuesAndAreNotInterchangeable() {
        Random random = new Random(SEED);
        for (int sample = 0; sample < SAMPLES; sample++) {
            byte[] noise = new byte[1 + random.nextInt(40)];
            random.nextBytes(noise);
            String candidate = new String(noise, StandardCharsets.ISO_8859_1);
            boolean isWellFormed = candidate.matches("[A-Za-z0-9][A-Za-z0-9._:-]{0,95}");
            if (isWellFormed) {
                assertDoesNotThrow(() -> PlayerId.of(candidate));
            } else {
                assertViolates(RuleId.IDENTIFIER_FORMAT, () -> PlayerId.of(candidate));
            }
        }
        assertNotEquals((Object) PlayerId.of("same-value"), MatchId.of("same-value"));
    }

    @Test
    void scalarValueTypesEnforceTheirRanges() {
        assertViolates(RuleId.SERVER_TICK_NON_NEGATIVE, () -> new ServerTick(-1));
        assertViolates(RuleId.AIM_ANGLE_RANGE, () -> new Aim(0f, 91f));
        assertEquals(-170f, new Aim(190f, 0f).yawDegrees(), 1e-4f);
        assertViolates(RuleId.SEMVER_FORMAT, () -> SemVer.parse("1.2"));
        assertViolates(RuleId.SEMVER_FORMAT, () -> SemVer.parse("1.2.x"));
        assertTrue(SemVer.parse("v2.10.0").isNewerThan(SemVer.parse("2.9.9")));
        assertViolates(RuleId.SCORE_RANGE, () -> new AnomalyScore(1.01f));
        assertViolates(RuleId.EMBEDDING_DIMENSION, () -> Embedding.of(1f, 2f));
        assertViolates(RuleId.RULE_MODIFIER_RANGE, () -> new RuleModifiers(9f, 300));
        assertViolates(RuleId.REGION_FORMAT, () -> new Region("Mars"));
    }

    @Test
    void embeddingsAreImmutableValues() {
        float[] source = {0.1f, 0.2f, 0.3f, 0.4f};
        Embedding embedding = Embedding.of(source);
        source[0] = 99f;
        embedding.toArray()[1] = 99f;
        assertEquals(Embedding.of(0.1f, 0.2f, 0.3f, 0.4f), embedding);
    }

    static void assertViolates(RuleId expectedRule, Executable construction) {
        ConstraintViolation violation = assertThrows(ConstraintViolation.class, construction);
        assertEquals(expectedRule, violation.rule(), violation.getMessage());
        assertEquals(expectedRule.level(), violation.level());
        if (expectedRule.level() == ConstraintLevel.FIELD) {
            assertEquals(ConstraintLevel.FIELD, violation.toRejection().level());
        }
    }

    private static float gaussian(Random random, float scale) {
        return (float) random.nextGaussian() * scale;
    }
}
