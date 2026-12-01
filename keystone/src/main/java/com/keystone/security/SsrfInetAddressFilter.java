// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.security;

import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class SsrfInetAddressFilter {
    private static final String REQUIRED_SCHEME = "https";
    private static final Set<String> BLOCKED_HOSTS = Set.of("localhost", "metadata.google.internal");
    private static final Set<String> INTERNAL_SUFFIXES = Set.of(".internal", ".local", ".localhost", ".lan");
    private static final Pattern IPV4_LITERAL = Pattern.compile("^\\d+\\.\\d+\\.\\d+\\.\\d+$");
    private static final String IPV6_SEPARATOR = ":";

    public void requireSafeSyntax(URI uri) {
        Objects.requireNonNull(uri, "URI cannot be null");
        if (!REQUIRED_SCHEME.equalsIgnoreCase(uri.getScheme())) {
            throw blocked("only https URIs may be contacted");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw blocked("URI has no host");
        }
        String normalizedHost = host.toLowerCase(Locale.ROOT);
        if (BLOCKED_HOSTS.contains(normalizedHost) || INTERNAL_SUFFIXES.stream().anyMatch(normalizedHost::endsWith)) {
            throw blocked("host " + host + " is internal");
        }
        if (isIpLiteral(normalizedHost)) {
            requirePublicAddresses(host);
        }
    }

    public void requireResolvesPublicly(URI uri) {
        requireSafeSyntax(uri);
        requirePublicAddresses(uri.getHost());
    }

    private static void requirePublicAddresses(String host) {
        try {
            for (InetAddress address : InetAddress.getAllByName(host)) {
                if (isPrivate(address)) {
                    throw blocked("host " + host + " resolves to a private address");
                }
            }
        } catch (UnknownHostException unresolvable) {
            throw blocked("host " + host + " does not resolve");
        }
    }

    private static boolean isPrivate(InetAddress address) {
        return address.isLoopbackAddress()
            || address.isLinkLocalAddress()
            || address.isSiteLocalAddress()
            || address.isAnyLocalAddress()
            || address.isMulticastAddress();
    }

    private static boolean isIpLiteral(String host) {
        return IPV4_LITERAL.matcher(host).matches() || host.contains(IPV6_SEPARATOR);
    }

    private static ConstraintViolation blocked(String detail) {
        return new ConstraintViolation(RuleId.EXTERNAL_URI_SAFETY, detail);
    }
}
