// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.domain.capability.DeveloperCapability;
import com.keystone.domain.capability.OperatorCapability;
import com.keystone.domain.capability.PartnerCapability;
import com.keystone.domain.capability.PlayerCapability;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;

@Configuration
public class OpenApiConfig {
    private static final String PLAYER_SCHEME = "playerSession";
    private static final String PARTNER_SCHEME = "partnerKey";
    private static final String DEVELOPER_SCHEME = "developerKey";
    private static final String OPERATOR_SCHEME = "operatorKey";
    private static final Map<Class<?>, String> SCHEME_BY_CAPABILITY = Map.of(
        PlayerCapability.class, PLAYER_SCHEME,
        PartnerCapability.class, PARTNER_SCHEME,
        DeveloperCapability.class, DEVELOPER_SCHEME,
        OperatorCapability.class, OPERATOR_SCHEME);

    static {
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(SCHEME_BY_CAPABILITY.keySet().toArray(Class<?>[]::new));
    }

    @Bean
    public OpenAPI keystoneOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Keystone API")
                .description("Typed resource governance for federated multiplayer games. "
                    + "Each operation lists the credential it needs; constraint failures return problem details with ruleId and level.")
                .version("v1"))
            .components(new Components()
                .addSecuritySchemes(PLAYER_SCHEME, new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")
                    .description("Session token from POST /api/v1/players, /players/sessions or /federation/embed-sessions"))
                .addSecuritySchemes(PARTNER_SCHEME, apiKeyHeader(CapabilityArgumentResolver.PARTNER_KEY_HEADER, "Partner API key from POST /api/v1/partners"))
                .addSecuritySchemes(DEVELOPER_SCHEME, apiKeyHeader(CapabilityArgumentResolver.DEVELOPER_KEY_HEADER, "Developer API key from POST /api/v1/developers"))
                .addSecuritySchemes(OPERATOR_SCHEME, apiKeyHeader(CapabilityArgumentResolver.OPERATOR_KEY_HEADER, "Operator key from keystone.security.operator-keys")));
    }

    @Bean
    public OperationCustomizer capabilitySecurity() {
        return (operation, handlerMethod) -> {
            Arrays.stream(handlerMethod.getMethodParameters())
                .map(MethodParameter::getParameterType)
                .map(SCHEME_BY_CAPABILITY::get)
                .filter(Objects::nonNull)
                .forEach(scheme -> operation.addSecurityItem(new SecurityRequirement().addList(scheme)));
            return operation;
        };
    }

    private static SecurityScheme apiKeyHeader(String headerName, String description) {
        return new SecurityScheme().type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER).name(headerName).description(description);
    }
}
