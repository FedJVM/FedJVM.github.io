// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.domain.capability.DeveloperCapability;
import com.keystone.domain.capability.OperatorCapability;
import com.keystone.domain.capability.PartnerCapability;
import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;
import com.keystone.governor.asset.AssetBundleGovernor;
import com.keystone.governor.federation.FederationGovernor;
import com.keystone.security.OperatorAuthenticator;
import com.keystone.security.SessionTokenCodec;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.time.Clock;
import java.util.Set;

@Component
public class CapabilityArgumentResolver implements HandlerMethodArgumentResolver {
    public static final String PARTNER_KEY_HEADER = "X-Partner-Key";
    public static final String DEVELOPER_KEY_HEADER = "X-Developer-Key";
    public static final String OPERATOR_KEY_HEADER = "X-Operator-Key";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final Set<Class<?>> CAPABILITY_TYPES = Set.of(
        PlayerCapability.class, PartnerCapability.class, DeveloperCapability.class, OperatorCapability.class);

    private final SessionTokenCodec sessionTokens;
    private final FederationGovernor federationGovernor;
    private final AssetBundleGovernor assetGovernor;
    private final OperatorAuthenticator operatorAuthenticator;
    private final Clock clock;

    public CapabilityArgumentResolver(
        SessionTokenCodec sessionTokens,
        FederationGovernor federationGovernor,
        AssetBundleGovernor assetGovernor,
        OperatorAuthenticator operatorAuthenticator,
        Clock clock
    ) {
        this.sessionTokens = sessionTokens;
        this.federationGovernor = federationGovernor;
        this.assetGovernor = assetGovernor;
        this.operatorAuthenticator = operatorAuthenticator;
        this.clock = clock;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return CAPABILITY_TYPES.contains(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(
        MethodParameter parameter,
        ModelAndViewContainer mavContainer,
        NativeWebRequest request,
        WebDataBinderFactory binderFactory
    ) {
        Class<?> capabilityType = parameter.getParameterType();
        if (capabilityType == PlayerCapability.class) {
            return sessionTokens.verify(bearerToken(request), clock.instant());
        }
        if (capabilityType == PartnerCapability.class) {
            return federationGovernor.authenticatePartner(requiredHeader(request, PARTNER_KEY_HEADER));
        }
        if (capabilityType == DeveloperCapability.class) {
            return assetGovernor.authenticateDeveloper(requiredHeader(request, DEVELOPER_KEY_HEADER));
        }
        return operatorAuthenticator.authenticate(requiredHeader(request, OPERATOR_KEY_HEADER));
    }

    private static String bearerToken(NativeWebRequest request) {
        String authorization = requiredHeader(request, HttpHeaders.AUTHORIZATION);
        if (!authorization.startsWith(BEARER_PREFIX)) {
            throw new ConstraintViolation(RuleId.CAPABILITY_MISSING, "Authorization must use the Bearer scheme");
        }
        return authorization.substring(BEARER_PREFIX.length());
    }

    private static String requiredHeader(NativeWebRequest request, String headerName) {
        String value = request.getHeader(headerName);
        if (value == null || value.isBlank()) {
            throw new ConstraintViolation(RuleId.CAPABILITY_MISSING, headerName + " header is required");
        }
        return value;
    }
}
