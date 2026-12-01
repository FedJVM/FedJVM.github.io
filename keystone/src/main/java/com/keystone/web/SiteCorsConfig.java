// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.config.KeystoneProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;

@Configuration
public class SiteCorsConfig implements WebMvcConfigurer {
    private static final String API_PATHS = "/api/**";
    private static final String[] ALLOWED_METHODS = {"GET", "POST", "PUT", "DELETE", "OPTIONS"};
    private static final String[] ALLOWED_HEADERS = {
        "Content-Type", "Authorization", "X-Partner-Key", "X-Developer-Key", "X-Operator-Key", "Last-Event-ID"};
    private static final Duration PREFLIGHT_CACHE_DURATION = Duration.ofMinutes(30);

    private final KeystoneProperties.Site site;

    public SiteCorsConfig(KeystoneProperties properties) {
        this.site = properties.site();
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping(API_PATHS)
            .allowedOriginPatterns(site.allowedOrigins().toArray(String[]::new))
            .allowedMethods(ALLOWED_METHODS)
            .allowedHeaders(ALLOWED_HEADERS)
            .allowCredentials(false)
            .allowPrivateNetwork(true)
            .maxAge(PREFLIGHT_CACHE_DURATION.toSeconds());
    }
}
