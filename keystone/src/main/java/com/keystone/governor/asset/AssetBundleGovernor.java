// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.asset;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.asset.AssetTier;
import com.keystone.domain.asset.BlobCoordinate;
import com.keystone.domain.asset.ClientScriptAsset;
import com.keystone.domain.asset.GameBundleManifest;
import com.keystone.domain.asset.GameBundleResource;
import com.keystone.domain.asset.PartnerBundleSyncState;
import com.keystone.domain.asset.ReleaseSignature;
import com.keystone.domain.asset.Rollout;
import com.keystone.domain.asset.SemVer;
import com.keystone.domain.capability.DeveloperCapability;
import com.keystone.domain.capability.SystemCapability;
import com.keystone.domain.federation.RuleModifiers;
import com.keystone.domain.game.DeveloperAccount;
import com.keystone.domain.game.GameResource;
import com.keystone.domain.identity.AssetId;
import com.keystone.domain.identity.BundleId;
import com.keystone.domain.identity.DeveloperId;
import com.keystone.domain.identity.DisplayName;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.identity.RulesetId;
import com.keystone.domain.mutation.ResourceKind;
import com.keystone.domain.mutation.ResourceNotFound;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.ruleset.GameRuleset;
import com.keystone.domain.ruleset.MatchRules;
import com.keystone.domain.ruleset.RulesetLimits;
import com.keystone.governor.EventTopics;
import com.keystone.governor.MutationGateway;
import com.keystone.governor.ResourceAccess;
import com.keystone.security.AssetLinkSigner;
import com.keystone.security.CryptographicDigests;
import com.keystone.security.RedactedSecret;
import com.keystone.security.SecretGenerator;
import com.keystone.storage.BlobStore;
import com.keystone.storage.EventBus;
import com.keystone.storage.GameCatalogStore;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AssetBundleGovernor {
    private static final String BUNDLE_BUCKET = "keystone-bundles";
    private static final String SCRIPT_CONTENT_TYPE = "application/javascript";
    private static final String SCRIPT_FILE_EXTENSION = ".js";

    private final GameCatalogStore catalog;
    private final BlobStore blobStore;
    private final EventBus eventBus;
    private final MutationGateway gateway;
    private final AssetLinkSigner linkSigner;
    private final RulesetDefaults rulesetDefaults;
    private final String signingSecret;
    private final long lightweightBudgetBytes;

    public AssetBundleGovernor(
        GameCatalogStore catalog,
        BlobStore blobStore,
        EventBus eventBus,
        MutationGateway gateway,
        AssetLinkSigner linkSigner,
        RulesetDefaults rulesetDefaults,
        KeystoneProperties properties
    ) {
        this.catalog = catalog;
        this.blobStore = blobStore;
        this.eventBus = eventBus;
        this.gateway = gateway;
        this.linkSigner = linkSigner;
        this.rulesetDefaults = rulesetDefaults;
        this.signingSecret = properties.security().signingSecret();
        this.lightweightBudgetBytes = properties.federation().maxLightweightBundleBytes();
    }

    public DeveloperRegistrationView registerDeveloper(DisplayName displayName) {
        DeveloperId developerId = DeveloperId.generate();
        RedactedSecret apiKey = SecretGenerator.generate(SecretGenerator.DEVELOPER_KEY_PREFIX);
        gateway.create(developerAccess(developerId), "registerDeveloper", SystemCapability.PUBLIC_REGISTRATION,
            () -> new DeveloperAccount(developerId, displayName, apiKey.fingerprint(), gateway.now()));
        return new DeveloperRegistrationView(developerId.value(), apiKey.rawSecret());
    }

    public DeveloperCapability authenticateDeveloper(String rawApiKey) {
        return catalog.findDeveloperByApiKey(new RedactedSecret(rawApiKey).fingerprint())
            .map(developer -> new DeveloperCapability(developer.developerId()))
            .orElseThrow(() -> new ConstraintViolation(RuleId.CREDENTIAL_INVALID, "developer API key is not recognized"));
    }

    public GameView registerGame(DeveloperCapability developer, GameId gameId, DisplayName title) {
        return GameView.of(gateway.create(gameAccess(gameId), "registerGame", developer,
            () -> new GameResource(gameId, title, developer.developerId(), gateway.now())).after());
    }

    public RulesetView draftRuleset(DeveloperCapability developer, GameId gameId, RulesetDocument document) {
        requireOwnedGame(developer, gameId);
        RulesetLimits limits = document.toLimits(rulesetDefaults.platformDefaults());
        int nextVersion = catalog.findRulesetsForGame(gameId).stream().mapToInt(GameRuleset::version).max().orElse(0) + 1;
        RulesetId rulesetId = RulesetId.of(gameId.value() + "-rules-v" + nextVersion);
        return RulesetView.of(gateway.create(rulesetAccess(rulesetId), "draftRuleset", developer,
            () -> GameRuleset.draft(rulesetId, gameId, nextVersion, limits, gateway.now())).after());
    }

    public RulesetView approveRuleset(DeveloperCapability developer, GameId gameId, RulesetId rulesetId) {
        requireOwnedGame(developer, gameId);
        return RulesetView.of(gateway.mutate(rulesetAccess(rulesetId), "approveRuleset", gameId, developer,
            (ruleset, ownerGame, capability) -> switch (ruleset) {
                case GameRuleset.Draft draft when draft.gameId().equals(ownerGame) -> draft.approve(gateway.now());
                case GameRuleset.Draft draft -> throw new ResourceNotFound(ResourceRef.of(ResourceKind.RULESET, rulesetId));
                default -> throw new ConstraintViolation(RuleId.RULESET_STATE, "only draft rulesets can be approved");
            }).after());
    }

    public List<RulesetView> listRulesets(DeveloperCapability developer, GameId gameId) {
        requireOwnedGame(developer, gameId);
        return catalog.findRulesetsForGame(gameId).stream().map(RulesetView::of).toList();
    }

    public ReleaseView stageRelease(DeveloperCapability developer, GameId gameId, ReleaseUpload upload) {
        requireOwnedGame(developer, gameId);
        GameRuleset ruleset = requireRulesetOfGame(gameId, upload.rulesetId());
        GameRuleset.requireApproved(ruleset);
        requireNewerThanEveryRelease(gameId, upload.version());

        BundleId bundleId = BundleId.of(gameId.value() + "-v" + upload.version());
        Set<ClientScriptAsset> assets = upload.assets().stream()
            .map(uploaded -> storeAsset(gameId, upload.version(), uploaded))
            .collect(Collectors.toSet());
        GameBundleManifest manifest = GameBundleManifest.partition(bundleId, gameId, upload.version(), assets);
        manifest.requireLiteWithin(lightweightBudgetBytes);

        GameBundleResource staged = gateway.create(releaseAccess(bundleId), "stageRelease", developer,
            () -> GameBundleResource.stage(manifest, upload.rulesetId(), gateway.now())).after();
        gateway.mutate(rulesetAccess(upload.rulesetId()), "bindToRelease", bundleId, developer,
            (current, release, capability) -> GameRuleset.bindToRelease(current, release, gateway.now()));
        return ReleaseView.of(staged);
    }

    public ReleaseView signRelease(DeveloperCapability developer, BundleId bundleId) {
        requireOwnedRelease(developer, bundleId);
        return ReleaseView.of(gateway.mutate(releaseAccess(bundleId), "signRelease", bundleId, developer,
            (release, ignored, capability) -> release.sign(computeReleaseSignature(release), gateway.now())).after());
    }

    public ReleaseView goLive(DeveloperCapability developer, BundleId bundleId, Rollout rollout) {
        requireOwnedRelease(developer, bundleId);
        GameBundleResource live = gateway.mutate(releaseAccess(bundleId), "goLive", rollout, developer,
            (release, requestedRollout, capability) -> release.goLive(requestedRollout, gateway.now())).after();
        announce(live, BundleEventKind.WENT_LIVE);
        return ReleaseView.of(live);
    }

    public ReleaseView retireRelease(DeveloperCapability developer, BundleId bundleId, Optional<BundleId> replacement) {
        GameBundleResource current = requireOwnedRelease(developer, bundleId);
        replacement.ifPresent(replacementId -> {
            GameBundleResource replacementRelease = requireRelease(replacementId);
            Constraints.require(replacementRelease.gameId().equals(current.gameId())
                    && replacementRelease.syncState() instanceof PartnerBundleSyncState.FederatedLive,
                RuleId.RELEASE_STATE, () -> "replacement must be a live release of the same game");
        });
        GameBundleResource retired = gateway.mutate(releaseAccess(bundleId), "retireRelease", replacement, developer,
            (release, replacementId, capability) -> release.retire(replacementId, gateway.now())).after();
        announce(retired, BundleEventKind.RETIRED);
        return ReleaseView.of(retired);
    }

    public ReleaseView describeRelease(DeveloperCapability developer, BundleId bundleId) {
        return ReleaseView.of(requireOwnedRelease(developer, bundleId));
    }

    public List<ReleaseView> listReleases(DeveloperCapability developer, GameId gameId) {
        requireOwnedGame(developer, gameId);
        return catalog.findReleasesForGame(gameId).stream().map(ReleaseView::of).toList();
    }

    public BootManifestView bootManifest(GameId gameId, AssetTier tier, PlayerOrigin origin) {
        GameBundleResource release = latestReleaseLiveFor(gameId, origin)
            .orElseThrow(() -> new ConstraintViolation(RuleId.CLIENT_VERSION_UNAVAILABLE,
                "no live release of " + gameId + " is available for this origin"));
        Instant now = gateway.now();
        List<AssetDescriptorView> assets = release.manifest().assetsFor(tier).stream()
            .sorted(Comparator.comparing(asset -> asset.assetId().value()))
            .map(asset -> new AssetDescriptorView(
                asset.assetId().value(),
                asset.slot().name(),
                linkSigner.signedDownloadUrl(release.bundleId(), asset.assetId(), now).toString(),
                asset.subresourceIntegrity().sha384(),
                asset.sizeBytes()))
            .toList();
        return new BootManifestView(
            gameId.value(),
            release.bundleId().value(),
            release.version().toString(),
            tier.name(),
            release.signature().map(ReleaseSignature::value).orElseThrow(),
            assets,
            ClientRulesView.of(requireRuleset(release.rulesetId()).limits()),
            null);
    }

    public AssetDownload downloadAsset(BundleId bundleId, AssetId assetId, long expiresAtEpochSecond, String signature) {
        linkSigner.requireValid(bundleId, assetId, expiresAtEpochSecond, signature, gateway.now());
        GameBundleResource release = requireRelease(bundleId);
        Constraints.require(release.isDownloadable(), RuleId.RELEASE_STATE,
            () -> "release " + bundleId + " is " + release.stageName() + " and cannot be downloaded");
        ClientScriptAsset asset = release.manifest().findAsset(assetId)
            .orElseThrow(() -> new ResourceNotFound(ResourceRef.of(ResourceKind.RELEASE, bundleId + "/" + assetId)));
        var storedBlob = blobStore.get(asset.location())
            .orElseThrow(() -> new IllegalStateException("blob missing for " + asset.location()));
        return new AssetDownload(storedBlob.content(), storedBlob.contentType(), asset.subresourceIntegrity(), asset.sha256());
    }

    public GameBundleResource requireJoinableVersion(GameId gameId, SemVer clientVersion, PlayerOrigin origin) {
        GameBundleResource release = catalog.findReleasesForGame(gameId).stream()
            .filter(candidate -> candidate.version().equals(clientVersion))
            .findFirst()
            .orElseThrow(() -> new ConstraintViolation(RuleId.CLIENT_VERSION_UNAVAILABLE,
                "client version " + clientVersion + " of " + gameId + " does not exist"));
        if (release.isRetired()) {
            String latest = latestReleaseLiveFor(gameId, origin).map(live -> live.version().toString()).orElse("none");
            throw new ConstraintViolation(RuleId.CLIENT_VERSION_RETIRED,
                "client version " + clientVersion + " is retired; hot-swap required to " + latest);
        }
        Constraints.require(release.isLiveFor(origin), RuleId.CLIENT_VERSION_UNAVAILABLE,
            () -> "client version " + clientVersion + " is not live for this origin");
        return release;
    }

    public MatchRules matchRulesFor(GameId gameId, Optional<RuleModifiers> hostModifiers) {
        GameBundleResource release = latestReleaseLiveFor(gameId, PlayerOrigin.DIRECT_PORTAL)
            .orElseThrow(() -> new ConstraintViolation(RuleId.CLIENT_VERSION_UNAVAILABLE, "no live release of " + gameId));
        GameRuleset ruleset = requireRuleset(release.rulesetId());
        return MatchRules.from(ruleset.rulesetId(), ruleset.limits(), hostModifiers);
    }

    private Optional<GameBundleResource> latestReleaseLiveFor(GameId gameId, PlayerOrigin origin) {
        return catalog.findReleasesForGame(gameId).stream()
            .filter(release -> release.isLiveFor(origin))
            .max(Comparator.comparing(GameBundleResource::version));
    }

    private ClientScriptAsset storeAsset(GameId gameId, SemVer version, UploadedAsset uploaded) {
        BlobCoordinate location = new BlobCoordinate(
            BUNDLE_BUCKET, gameId.value() + "/" + version + "/" + uploaded.assetId().value() + SCRIPT_FILE_EXTENSION);
        blobStore.put(location, uploaded.content(), SCRIPT_CONTENT_TYPE);
        return new ClientScriptAsset(
            uploaded.assetId(),
            uploaded.slot(),
            uploaded.tier(),
            location,
            uploaded.content().sizeBytes(),
            uploaded.content().sha256(),
            uploaded.content().subresourceIntegrity(),
            uploaded.dependencies());
    }

    private ReleaseSignature computeReleaseSignature(GameBundleResource release) {
        String assetDigests = release.manifest().fullAssets().stream()
            .sorted(Comparator.comparing(asset -> asset.assetId().value()))
            .map(asset -> asset.assetId().value() + "=" + asset.subresourceIntegrity().sha384())
            .collect(Collectors.joining(","));
        String canonicalManifest = String.join("|",
            release.bundleId().value(), release.gameId().value(), release.version().toString(),
            release.rulesetId().value(), assetDigests);
        return new ReleaseSignature(CryptographicDigests.signHmacSha256(canonicalManifest, signingSecret));
    }

    private void announce(GameBundleResource release, BundleEventKind kind) {
        Rollout rollout = switch (release.syncState()) {
            case PartnerBundleSyncState.FederatedLive live -> live.rollout();
            default -> Rollout.ALL_PARTNERS;
        };
        eventBus.publish(EventTopics.BUNDLE_UPDATES, new BundleUpdatedEvent(
            release.gameId(), release.bundleId(), release.version(), kind, release.manifest().totalLiteBytes(),
            release.signature().orElseThrow(), rollout, gateway.now()));
    }

    private void requireNewerThanEveryRelease(GameId gameId, SemVer version) {
        catalog.findReleasesForGame(gameId).stream()
            .map(GameBundleResource::version)
            .max(Comparator.naturalOrder())
            .ifPresent(latest -> Constraints.require(version.isNewerThan(latest), RuleId.RELEASE_VERSION_MONOTONIC,
                () -> "version " + version + " must be greater than existing release " + latest));
    }

    private GameResource requireOwnedGame(DeveloperCapability developer, GameId gameId) {
        GameResource game = catalog.findGame(gameId)
            .orElseThrow(() -> new ResourceNotFound(ResourceRef.of(ResourceKind.GAME, gameId)));
        game.requireOwnedBy(developer);
        return game;
    }

    private GameBundleResource requireOwnedRelease(DeveloperCapability developer, BundleId bundleId) {
        GameBundleResource release = requireRelease(bundleId);
        requireOwnedGame(developer, release.gameId());
        return release;
    }

    private GameBundleResource requireRelease(BundleId bundleId) {
        return catalog.findRelease(bundleId)
            .orElseThrow(() -> new ResourceNotFound(ResourceRef.of(ResourceKind.RELEASE, bundleId)));
    }

    private GameRuleset requireRuleset(RulesetId rulesetId) {
        return catalog.findRuleset(rulesetId)
            .orElseThrow(() -> new ResourceNotFound(ResourceRef.of(ResourceKind.RULESET, rulesetId)));
    }

    private GameRuleset requireRulesetOfGame(GameId gameId, RulesetId rulesetId) {
        GameRuleset ruleset = requireRuleset(rulesetId);
        if (!ruleset.gameId().equals(gameId)) {
            throw new ResourceNotFound(ResourceRef.of(ResourceKind.RULESET, rulesetId));
        }
        return ruleset;
    }

    private ResourceAccess<DeveloperAccount> developerAccess(DeveloperId developerId) {
        return new ResourceAccess<>(ResourceRef.of(ResourceKind.DEVELOPER, developerId),
            () -> catalog.findDeveloper(developerId), catalog::saveDeveloper);
    }

    private ResourceAccess<GameResource> gameAccess(GameId gameId) {
        return new ResourceAccess<>(ResourceRef.of(ResourceKind.GAME, gameId), () -> catalog.findGame(gameId), catalog::saveGame);
    }

    private ResourceAccess<GameRuleset> rulesetAccess(RulesetId rulesetId) {
        return new ResourceAccess<>(ResourceRef.of(ResourceKind.RULESET, rulesetId),
            () -> catalog.findRuleset(rulesetId), catalog::saveRuleset);
    }

    private ResourceAccess<GameBundleResource> releaseAccess(BundleId bundleId) {
        return new ResourceAccess<>(ResourceRef.of(ResourceKind.RELEASE, bundleId),
            () -> catalog.findRelease(bundleId), catalog::saveRelease);
    }
}
