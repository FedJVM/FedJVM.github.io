// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.federation;

import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

public record PartnerOriginDomain(URI origin) {
    private static final String REQUIRED_SCHEME = "https";
    private static final String WILDCARD = "*";
    private static final String ROOT_PATH = "/";

    public PartnerOriginDomain {
        Constraints.requirePresent(origin, "origin");
        URI candidate = origin;
        Constraints.require(REQUIRED_SCHEME.equalsIgnoreCase(candidate.getScheme()), RuleId.PARTNER_ORIGIN_FORMAT,
            () -> "partner origin requires the https scheme");
        Constraints.require(isValidHost(candidate.getHost()), RuleId.PARTNER_ORIGIN_FORMAT,
            () -> "partner origin has an invalid or wildcard host");
        Constraints.require(candidate.getUserInfo() == null && candidate.getQuery() == null && candidate.getFragment() == null,
            RuleId.PARTNER_ORIGIN_FORMAT, () -> "partner origin must not contain credentials, query or fragment");
        Constraints.require(isRootPath(candidate.getRawPath()), RuleId.PARTNER_ORIGIN_FORMAT,
            () -> "partner origin must not contain a path");
        origin = URI.create(REQUIRED_SCHEME + "://" + candidate.getHost().toLowerCase(Locale.ROOT)
            + (candidate.getPort() == -1 ? "" : ":" + candidate.getPort()));
    }

    public static PartnerOriginDomain of(String originUri) {
        Constraints.requirePresent(originUri, "origin");
        Constraints.require(!originUri.contains(WILDCARD), RuleId.PARTNER_ORIGIN_FORMAT,
            () -> "wildcards are forbidden in partner origins");
        try {
            return new PartnerOriginDomain(new URI(originUri));
        } catch (URISyntaxException malformed) {
            throw new ConstraintViolation(RuleId.PARTNER_ORIGIN_FORMAT, "partner origin is not a valid URI");
        }
    }

    public boolean matchesHeader(String originHeader) {
        if (originHeader == null) {
            return false;
        }
        try {
            return equals(new PartnerOriginDomain(new URI(originHeader)));
        } catch (URISyntaxException | ConstraintViolation unparseable) {
            return false;
        }
    }

    @Override
    public String toString() {
        return origin.toString();
    }

    private static boolean isValidHost(String host) {
        return host != null && !host.isBlank() && !host.contains(WILDCARD) && host.contains(".");
    }

    private static boolean isRootPath(String rawPath) {
        return rawPath == null || rawPath.isEmpty() || ROOT_PATH.equals(rawPath);
    }
}
