// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.domain.capability.OperatorCapability;
import com.keystone.domain.identity.MatchId;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.TenantId;
import com.keystone.domain.identity.VerdictId;
import com.keystone.domain.mutation.ResourceKind;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.governor.MutationGateway;
import com.keystone.governor.TransitionView;
import com.keystone.governor.anticheat.AntiCheatGovernor;
import com.keystone.governor.anticheat.AntiCheatPolicyView;
import com.keystone.governor.anticheat.VerdictCaseView;
import com.keystone.governor.arena.AuthoritativeArenaGovernor;
import com.keystone.governor.arena.MatchSummaryView;
import com.keystone.governor.arena.OperatorMatchView;
import com.keystone.governor.federation.FederationGovernor;
import com.keystone.governor.federation.PartnerSettingsView;
import com.keystone.governor.social.PlayerProfileView;
import com.keystone.governor.social.SocialGraphGovernor;
import com.keystone.web.request.PolicyRequest;
import com.keystone.web.request.ReviewRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/operator")
public class OperatorController {
    private static final int MAX_HISTORY_ROWS = 1_000;

    private final AntiCheatGovernor antiCheatGovernor;
    private final SocialGraphGovernor socialGovernor;
    private final FederationGovernor federationGovernor;
    private final AuthoritativeArenaGovernor arenaGovernor;
    private final MutationGateway gateway;

    public OperatorController(
        AntiCheatGovernor antiCheatGovernor,
        SocialGraphGovernor socialGovernor,
        FederationGovernor federationGovernor,
        AuthoritativeArenaGovernor arenaGovernor,
        MutationGateway gateway
    ) {
        this.antiCheatGovernor = antiCheatGovernor;
        this.socialGovernor = socialGovernor;
        this.federationGovernor = federationGovernor;
        this.arenaGovernor = arenaGovernor;
        this.gateway = gateway;
    }

    @GetMapping("/quarantines")
    public List<VerdictCaseView> quarantines(OperatorCapability operator) {
        return antiCheatGovernor.quarantinedCases(operator);
    }

    @GetMapping("/verdicts/{verdictId}")
    public VerdictCaseView verdict(OperatorCapability operator, @PathVariable String verdictId) {
        return antiCheatGovernor.verdictCase(operator, VerdictId.of(verdictId));
    }

    @PostMapping("/verdicts/{verdictId}/uphold")
    public VerdictCaseView uphold(OperatorCapability operator, @PathVariable String verdictId, @RequestBody ReviewRequest request) {
        return antiCheatGovernor.upholdVerdict(operator, VerdictId.of(verdictId), request.liftNote());
    }

    @PostMapping("/verdicts/{verdictId}/overturn")
    public VerdictCaseView overturn(OperatorCapability operator, @PathVariable String verdictId, @RequestBody ReviewRequest request) {
        return antiCheatGovernor.overturnVerdict(operator, VerdictId.of(verdictId), request.liftNote());
    }

    @PostMapping("/players/{playerId}/restrict")
    public PlayerProfileView restrict(OperatorCapability operator, @PathVariable String playerId, @RequestBody ReviewRequest request) {
        return socialGovernor.restrict(PlayerId.of(playerId), request.liftNote(), operator);
    }

    @PostMapping("/players/{playerId}/ban")
    public PlayerProfileView ban(OperatorCapability operator, @PathVariable String playerId, @RequestBody ReviewRequest request) {
        return socialGovernor.ban(PlayerId.of(playerId), request.liftNote(), operator);
    }

    @PostMapping("/players/{playerId}/reinstate")
    public PlayerProfileView reinstate(OperatorCapability operator, @PathVariable String playerId) {
        return socialGovernor.reinstate(PlayerId.of(playerId), operator);
    }

    @GetMapping("/partners")
    public List<PartnerSettingsView> partners(OperatorCapability operator) {
        return federationGovernor.listPartners(operator);
    }

    @PostMapping("/partners/{tenantId}/activate")
    public PartnerSettingsView activatePartner(OperatorCapability operator, @PathVariable String tenantId) {
        return federationGovernor.activatePartner(operator, TenantId.of(tenantId));
    }

    @PostMapping("/partners/{tenantId}/suspend")
    public PartnerSettingsView suspendPartner(OperatorCapability operator, @PathVariable String tenantId, @RequestBody ReviewRequest request) {
        return federationGovernor.suspendPartner(operator, TenantId.of(tenantId), request.liftNote());
    }

    @PostMapping("/partners/{tenantId}/offboard")
    public PartnerSettingsView offboardPartner(OperatorCapability operator, @PathVariable String tenantId) {
        return federationGovernor.offboardPartner(operator, TenantId.of(tenantId));
    }

    @GetMapping("/matches")
    public List<MatchSummaryView> matches(OperatorCapability operator) {
        return arenaGovernor.listMatches(operator);
    }

    @GetMapping("/matches/{matchId}")
    public OperatorMatchView match(OperatorCapability operator, @PathVariable String matchId) {
        return arenaGovernor.operatorView(MatchId.of(matchId), operator);
    }

    @GetMapping("/transitions")
    public List<TransitionView> transitions(
        OperatorCapability operator,
        @RequestParam(required = false) ResourceKind resource,
        @RequestParam(required = false) String id,
        @RequestParam(defaultValue = "100") int limit
    ) {
        int boundedLimit = Math.clamp(limit, 1, MAX_HISTORY_ROWS);
        if (resource == null || id == null) {
            return gateway.recentHistory(boundedLimit);
        }
        return gateway.history(new ResourceRef(resource, id), boundedLimit);
    }

    @GetMapping("/anticheat/policy")
    public AntiCheatPolicyView policy(OperatorCapability operator) {
        return antiCheatGovernor.policy(operator);
    }

    @PutMapping("/anticheat/policy")
    public AntiCheatPolicyView revisePolicy(OperatorCapability operator, @RequestBody PolicyRequest request) {
        return antiCheatGovernor.revisePolicy(operator, request.liftThresholds(), request.liftRejectionsBeforeQuarantine());
    }
}
