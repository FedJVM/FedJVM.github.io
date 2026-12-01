// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.federation;

import com.keystone.domain.asset.AssetSlot;
import com.keystone.domain.asset.AssetTier;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;

import java.net.URI;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

public record TenantCustomizationSpec(
    AssetTier tier,
    Map<AssetSlot, URI> spriteOverrides,
    Map<String, String> cssVariables,
    RuleModifiers ruleModifiers,
    ResourceQuotaByteLimit quota,
    long estimatedOverlayBytes
) {
    public static final int MAX_CSS_VARIABLES = 64;
    private static final Pattern CSS_VARIABLE_NAME = Pattern.compile("--[a-z0-9]+(-[a-z0-9]+)*");
    private static final Pattern CSS_VARIABLE_VALUE = Pattern.compile("[#%(),.\\w\\s-]{1,128}");
    private static final String REQUIRED_OVERRIDE_SCHEME = "https";
    private static final long DEFAULT_OVERLAY_BYTES = 1_024L;

    public TenantCustomizationSpec {
        Objects.requireNonNull(tier, "tier required");
        Objects.requireNonNull(ruleModifiers, "ruleModifiers required");
        Objects.requireNonNull(quota, "quota required");
        spriteOverrides = Map.copyOf(spriteOverrides);
        cssVariables = Map.copyOf(cssVariables);
        spriteOverrides.forEach(TenantCustomizationSpec::requirePermittedOverride);
        requireSafeCssVariables(cssVariables);
        requireWithinQuota(estimatedOverlayBytes, quota);
    }

    public static TenantCustomizationSpec defaults() {
        return new TenantCustomizationSpec(
            AssetTier.LIGHTWEIGHT, Map.of(), Map.of("--theme-bg", "#0b0e14"), RuleModifiers.STANDARD,
            ResourceQuotaByteLimit.LIGHTWEIGHT_CEILING, DEFAULT_OVERLAY_BYTES);
    }

    private static void requirePermittedOverride(AssetSlot slot, URI overrideUri) {
        Constraints.require(!slot.isAuthoritativeProtected(), RuleId.PROTECTED_SLOT,
            () -> "partners cannot override protected slot " + slot);
        Constraints.require(overrideUri != null && REQUIRED_OVERRIDE_SCHEME.equalsIgnoreCase(overrideUri.getScheme()),
            RuleId.EXTERNAL_URI_SAFETY, () -> "override for slot " + slot + " must use https");
    }

    private static void requireSafeCssVariables(Map<String, String> cssVariables) {
        Constraints.require(cssVariables.size() <= MAX_CSS_VARIABLES, RuleId.CSS_VARIABLE_FORMAT,
            () -> "at most " + MAX_CSS_VARIABLES + " CSS variables are allowed");
        cssVariables.forEach((name, value) -> Constraints.require(
            CSS_VARIABLE_NAME.matcher(name).matches() && CSS_VARIABLE_VALUE.matcher(value).matches(),
            RuleId.CSS_VARIABLE_FORMAT, () -> "CSS variable " + name + " has an unsafe name or value"));
    }

    private static void requireWithinQuota(long estimatedOverlayBytes, ResourceQuotaByteLimit quota) {
        Constraints.require(estimatedOverlayBytes >= 0L && estimatedOverlayBytes <= quota.maxBytes(), RuleId.OVERLAY_QUOTA,
            () -> "overlay of %d bytes exceeds quota of %d bytes".formatted(estimatedOverlayBytes, quota.maxBytes()));
    }
}
