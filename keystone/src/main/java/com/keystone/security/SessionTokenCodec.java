// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.security;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.federation.PartnerOriginDomain;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.SessionId;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

@Component
public class SessionTokenCodec {
    private static final String FORMAT_VERSION = "v1";
    private static final String FIELD_DELIMITER = "|";
    private static final String FIELD_DELIMITER_PATTERN = "\\|";
    private static final String SIGNATURE_DELIMITER = ".";
    private static final String ABSENT = "-";
    private static final int FIELD_COUNT = 6;

    private final String signingSecret;

    public SessionTokenCodec(KeystoneProperties properties) {
        this.signingSecret = properties.security().signingSecret();
    }

    public RedactedSecret issue(PlayerCapability capability) {
        String payload = String.join(FIELD_DELIMITER,
            FORMAT_VERSION,
            capability.sessionId().value(),
            capability.playerId().value(),
            capability.origin().tenantId().map(TenantId::value).orElse(ABSENT),
            capability.boundOrigin().map(PartnerOriginDomain::toString).orElse(ABSENT),
            Long.toString(capability.expiresAt().getEpochSecond()));
        String encodedPayload = Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        RedactedSecret token = new RedactedSecret(
            encodedPayload + SIGNATURE_DELIMITER + CryptographicDigests.signHmacSha256(encodedPayload, signingSecret));
        SessionIssuedEvent.commitFor(capability.sessionId().value(), capability.playerId().value(),
            capability.origin().tenantId().map(TenantId::value).orElse(ABSENT), token);
        return token;
    }

    public PlayerCapability verify(String presentedToken, Instant now) {
        if (presentedToken == null) {
            throw invalid();
        }
        int signatureStart = presentedToken.lastIndexOf(SIGNATURE_DELIMITER);
        if (signatureStart <= 0) {
            throw invalid();
        }
        String encodedPayload = presentedToken.substring(0, signatureStart);
        String presentedSignature = presentedToken.substring(signatureStart + 1);
        if (!CryptographicDigests.isSameSignature(CryptographicDigests.signHmacSha256(encodedPayload, signingSecret), presentedSignature)) {
            throw invalid();
        }
        PlayerCapability capability = decode(encodedPayload);
        if (!now.isBefore(capability.expiresAt())) {
            throw new ConstraintViolation(RuleId.SESSION_EXPIRED, "session " + capability.sessionId() + " has expired");
        }
        return capability;
    }

    private static PlayerCapability decode(String encodedPayload) {
        try {
            String[] fields = new String(Base64.getUrlDecoder().decode(encodedPayload), StandardCharsets.UTF_8)
                .split(FIELD_DELIMITER_PATTERN);
            if (fields.length != FIELD_COUNT || !FORMAT_VERSION.equals(fields[0])) {
                throw invalid();
            }
            Optional<TenantId> tenantId = optionalField(fields[3]).map(TenantId::of);
            return new PlayerCapability(
                PlayerId.of(fields[2]),
                SessionId.of(fields[1]),
                PlayerOrigin.from(tenantId),
                optionalField(fields[4]).map(PartnerOriginDomain::of),
                Instant.ofEpochSecond(Long.parseLong(fields[5])));
        } catch (IllegalArgumentException malformed) {
            throw invalid();
        }
    }

    private static Optional<String> optionalField(String field) {
        return ABSENT.equals(field) ? Optional.empty() : Optional.of(field);
    }

    private static ConstraintViolation invalid() {
        return new ConstraintViolation(RuleId.CREDENTIAL_INVALID, "session token is not valid");
    }
}
