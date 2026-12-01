// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.storage;

import com.keystone.domain.asset.GameBundleResource;
import com.keystone.domain.capability.CredentialFingerprint;
import com.keystone.domain.game.DeveloperAccount;
import com.keystone.domain.game.GameResource;
import com.keystone.domain.identity.BundleId;
import com.keystone.domain.identity.DeveloperId;
import com.keystone.domain.identity.GameId;
import com.keystone.domain.identity.RulesetId;
import com.keystone.domain.ruleset.GameRuleset;

import java.util.List;
import java.util.Optional;

public interface GameCatalogStore {
    void saveDeveloper(DeveloperAccount developer);

    Optional<DeveloperAccount> findDeveloper(DeveloperId developerId);

    Optional<DeveloperAccount> findDeveloperByApiKey(CredentialFingerprint apiKeyFingerprint);

    void saveGame(GameResource game);

    Optional<GameResource> findGame(GameId gameId);

    void saveRuleset(GameRuleset ruleset);

    Optional<GameRuleset> findRuleset(RulesetId rulesetId);

    List<GameRuleset> findRulesetsForGame(GameId gameId);

    void saveRelease(GameBundleResource release);

    Optional<GameBundleResource> findRelease(BundleId bundleId);

    List<GameBundleResource> findReleasesForGame(GameId gameId);
}
