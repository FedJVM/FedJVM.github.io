// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.domain.capability.DeveloperCapability;
import com.keystone.domain.identity.BundleId;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.RulesetId;
import com.keystone.domain.mutation.ResourceKind;
import com.keystone.domain.mutation.ResourceNotFound;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.asset.Rollout;
import com.keystone.governor.asset.AssetBundleGovernor;
import com.keystone.governor.asset.DeveloperRegistrationView;
import com.keystone.governor.asset.GameView;
import com.keystone.governor.asset.ReleaseView;
import com.keystone.governor.asset.RulesetDocument;
import com.keystone.governor.asset.RulesetView;
import com.keystone.governor.federation.FederationGovernor;
import com.keystone.web.request.DeveloperRegistrationRequest;
import com.keystone.web.request.GameRegistrationRequest;
import com.keystone.web.request.GoLiveRequest;
import com.keystone.web.request.ReleaseUploadRequest;
import com.keystone.web.request.RetireRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1")
public class DeveloperController {
    private final AssetBundleGovernor assetGovernor;
    private final FederationGovernor federationGovernor;

    public DeveloperController(AssetBundleGovernor assetGovernor, FederationGovernor federationGovernor) {
        this.assetGovernor = assetGovernor;
        this.federationGovernor = federationGovernor;
    }

    @PostMapping("/developers")
    @ResponseStatus(HttpStatus.CREATED)
    public DeveloperRegistrationView registerDeveloper(@RequestBody DeveloperRegistrationRequest request) {
        return assetGovernor.registerDeveloper(request.liftDisplayName());
    }

    @PostMapping("/games")
    @ResponseStatus(HttpStatus.CREATED)
    public GameView registerGame(DeveloperCapability developer, @RequestBody GameRegistrationRequest request) {
        return assetGovernor.registerGame(developer, request.liftGameId(), request.liftTitle());
    }

    @GetMapping("/games/{gameId}/rulesets")
    public List<RulesetView> listRulesets(DeveloperCapability developer, @PathVariable String gameId) {
        return assetGovernor.listRulesets(developer, GameId.of(gameId));
    }

    @PostMapping("/games/{gameId}/rulesets")
    @ResponseStatus(HttpStatus.CREATED)
    public RulesetView draftRuleset(DeveloperCapability developer, @PathVariable String gameId, @RequestBody RulesetDocument document) {
        return assetGovernor.draftRuleset(developer, GameId.of(gameId), document);
    }

    @PostMapping("/games/{gameId}/rulesets/{rulesetId}/approve")
    public RulesetView approveRuleset(DeveloperCapability developer, @PathVariable String gameId, @PathVariable String rulesetId) {
        return assetGovernor.approveRuleset(developer, GameId.of(gameId), RulesetId.of(rulesetId));
    }

    @GetMapping("/games/{gameId}/releases")
    public List<ReleaseView> listReleases(DeveloperCapability developer, @PathVariable String gameId) {
        return assetGovernor.listReleases(developer, GameId.of(gameId));
    }

    @PostMapping("/games/{gameId}/releases")
    @ResponseStatus(HttpStatus.CREATED)
    public ReleaseView stageRelease(DeveloperCapability developer, @PathVariable String gameId, @RequestBody ReleaseUploadRequest request) {
        return assetGovernor.stageRelease(developer, GameId.of(gameId), request.lift());
    }

    @GetMapping("/games/{gameId}/releases/{bundleId}")
    public ReleaseView describeRelease(DeveloperCapability developer, @PathVariable String gameId, @PathVariable String bundleId) {
        return requireOfGame(gameId, assetGovernor.describeRelease(developer, BundleId.of(bundleId)));
    }

    @PostMapping("/games/{gameId}/releases/{bundleId}/sign")
    public ReleaseView signRelease(DeveloperCapability developer, @PathVariable String gameId, @PathVariable String bundleId) {
        describeRelease(developer, gameId, bundleId);
        return assetGovernor.signRelease(developer, BundleId.of(bundleId));
    }

    @PostMapping("/games/{gameId}/releases/{bundleId}/go-live")
    public ReleaseView goLive(
        DeveloperCapability developer,
        @PathVariable String gameId,
        @PathVariable String bundleId,
        @RequestBody(required = false) GoLiveRequest request
    ) {
        describeRelease(developer, gameId, bundleId);
        Rollout rollout = Optional.ofNullable(request).map(GoLiveRequest::liftRollout).orElse(Rollout.ALL_PARTNERS);
        if (rollout instanceof Rollout.SelectedPartners selected) {
            federationGovernor.requireActivePartners(selected.tenantIds());
        }
        return assetGovernor.goLive(developer, BundleId.of(bundleId), rollout);
    }

    @PostMapping("/games/{gameId}/releases/{bundleId}/retire")
    public ReleaseView retireRelease(
        DeveloperCapability developer,
        @PathVariable String gameId,
        @PathVariable String bundleId,
        @RequestBody(required = false) RetireRequest request
    ) {
        describeRelease(developer, gameId, bundleId);
        return assetGovernor.retireRelease(developer, BundleId.of(bundleId),
            Optional.ofNullable(request).flatMap(RetireRequest::liftReplacement));
    }

    @GetMapping("/games/{gameId}/releases/{bundleId}/adoption")
    public AdoptionView adoption(DeveloperCapability developer, @PathVariable String gameId, @PathVariable String bundleId) {
        ReleaseView release = describeRelease(developer, gameId, bundleId);
        Map<String, String> partnerVersions = federationGovernor.partnerVersionsFor(GameId.of(gameId));
        List<String> partnersOnThisVersion = partnerVersions.entrySet().stream()
            .filter(entry -> entry.getValue().equals(release.version()))
            .map(Map.Entry::getKey)
            .sorted()
            .toList();
        return new AdoptionView(release, partnersOnThisVersion, partnerVersions);
    }

    private static ReleaseView requireOfGame(String gameId, ReleaseView release) {
        if (!release.gameId().equals(gameId)) {
            throw new ResourceNotFound(ResourceRef.of(ResourceKind.RELEASE, release.bundleId()));
        }
        return release;
    }
}
