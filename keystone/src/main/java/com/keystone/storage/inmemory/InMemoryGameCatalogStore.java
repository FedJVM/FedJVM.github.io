// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage.inmemory;

import com.keystone.domain.asset.GameBundleResource;
import com.keystone.domain.capability.CredentialFingerprint;
import com.keystone.domain.game.DeveloperAccount;
import com.keystone.domain.game.GameResource;
import com.keystone.domain.identity.BundleId;
import com.keystone.domain.identity.DeveloperId;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.RulesetId;
import com.keystone.domain.ruleset.GameRuleset;
import com.keystone.storage.GameCatalogStore;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@InMemoryInfrastructure
public class InMemoryGameCatalogStore implements GameCatalogStore {
    private final Map<DeveloperId, DeveloperAccount> developersById = new ConcurrentHashMap<>();
    private final Map<GameId, GameResource> gamesById = new ConcurrentHashMap<>();
    private final Map<RulesetId, GameRuleset> rulesetsById = new ConcurrentHashMap<>();
    private final Map<BundleId, GameBundleResource> releasesById = new ConcurrentHashMap<>();

    @Override
    public void saveDeveloper(DeveloperAccount developer) {
        developersById.put(developer.developerId(), developer);
    }

    @Override
    public Optional<DeveloperAccount> findDeveloper(DeveloperId developerId) {
        return Optional.ofNullable(developersById.get(developerId));
    }

    @Override
    public Optional<DeveloperAccount> findDeveloperByApiKey(CredentialFingerprint apiKeyFingerprint) {
        return developersById.values().stream()
            .filter(developer -> developer.apiKeyFingerprint().matches(apiKeyFingerprint))
            .findFirst();
    }

    @Override
    public void saveGame(GameResource game) {
        gamesById.put(game.gameId(), game);
    }

    @Override
    public Optional<GameResource> findGame(GameId gameId) {
        return Optional.ofNullable(gamesById.get(gameId));
    }

    @Override
    public void saveRuleset(GameRuleset ruleset) {
        rulesetsById.put(ruleset.rulesetId(), ruleset);
    }

    @Override
    public Optional<GameRuleset> findRuleset(RulesetId rulesetId) {
        return Optional.ofNullable(rulesetsById.get(rulesetId));
    }

    @Override
    public List<GameRuleset> findRulesetsForGame(GameId gameId) {
        return rulesetsById.values().stream()
            .filter(ruleset -> ruleset.gameId().equals(gameId))
            .sorted(Comparator.comparingInt(GameRuleset::version))
            .toList();
    }

    @Override
    public void saveRelease(GameBundleResource release) {
        releasesById.put(release.bundleId(), release);
    }

    @Override
    public Optional<GameBundleResource> findRelease(BundleId bundleId) {
        return Optional.ofNullable(releasesById.get(bundleId));
    }

    @Override
    public List<GameBundleResource> findReleasesForGame(GameId gameId) {
        return releasesById.values().stream()
            .filter(release -> release.gameId().equals(gameId))
            .sorted(Comparator.comparing(GameBundleResource::version))
            .toList();
    }
}
