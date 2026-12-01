// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.governor.social;

import com.keystone.config.KeystoneProperties;
import com.keystone.domain.capability.Capability;
import com.keystone.domain.capability.OperatorCapability;
import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.capability.SystemCapability;
import com.keystone.domain.identity.DisplayName;
import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.identity.PlayerOrigin;
import com.keystone.domain.mutation.ResourceKind;
import com.keystone.domain.mutation.ResourceNotFound;
import com.keystone.domain.mutation.ResourceRef;
import com.keystone.domain.rules.ConstraintViolation;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.social.ExternalIdentity;
import com.keystone.domain.social.PlayerAccount;
import com.keystone.domain.social.PlayerGraphResource;
import com.keystone.domain.social.PlayerStanding;
import com.keystone.domain.social.Region;
import com.keystone.domain.social.SkillRating;
import com.keystone.governor.MutationGateway;
import com.keystone.governor.ResourceAccess;
import com.keystone.governor.economy.EconomyLedgerGovernor;
import com.keystone.security.PasswordHasher;
import com.keystone.storage.PlayerGraphStore;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

@Service
public class SocialGraphGovernor {
    private static final SystemCapability FEDERATED_PROVISIONING = new SystemCapability("federated-provisioning");
    private static final String FEDERATED_NAME_PREFIX = "guest-";
    private static final int FEDERATED_NAME_SUFFIX_LENGTH = 8;

    private final PlayerGraphStore graphStore;
    private final MutationGateway gateway;
    private final EconomyLedgerGovernor economyGovernor;
    private final PlayerSessions playerSessions;
    private final Duration sessionTtl;

    public SocialGraphGovernor(
        PlayerGraphStore graphStore,
        MutationGateway gateway,
        EconomyLedgerGovernor economyGovernor,
        PlayerSessions playerSessions,
        KeystoneProperties properties
    ) {
        this.graphStore = graphStore;
        this.gateway = gateway;
        this.economyGovernor = economyGovernor;
        this.playerSessions = playerSessions;
        this.sessionTtl = properties.security().playerSessionTtl();
    }

    public PlayerSessionView registerPortalPlayer(DisplayName displayName, String rawPassword, Region region) {
        PlayerId playerId = PlayerId.generate();
        var passwordHash = PasswordHasher.hash(rawPassword);
        provision(playerId, region, PlayerOrigin.DIRECT_PORTAL, SystemCapability.PUBLIC_REGISTRATION,
            () -> PlayerAccount.portal(playerId, displayName, passwordHash, gateway.now()));
        return startPortalSession(playerId);
    }

    public PlayerSessionView loginPortalPlayer(PlayerId playerId, String rawPassword) {
        PlayerAccount account = graphStore.findAccount(playerId).orElseThrow(SocialGraphGovernor::invalidLogin);
        boolean isPasswordCorrect = account.passwordHash().map(hash -> PasswordHasher.matches(rawPassword, hash)).orElse(false);
        if (!isPasswordCorrect) {
            throw invalidLogin();
        }
        requireNotBanned(playerId);
        return startPortalSession(playerId);
    }

    public PlayerId linkExternalIdentity(ExternalIdentity identity, Region region) {
        return graphStore.findAccountByExternalIdentity(identity)
            .map(PlayerAccount::playerId)
            .orElseGet(() -> {
                PlayerId playerId = PlayerId.generate();
                DisplayName guestName = new DisplayName(FEDERATED_NAME_PREFIX + playerId.value().substring(
                    playerId.value().length() - FEDERATED_NAME_SUFFIX_LENGTH));
                provision(playerId, region, PlayerOrigin.viaPartner(identity.tenantId()), FEDERATED_PROVISIONING,
                    () -> PlayerAccount.federated(playerId, guestName, identity, gateway.now()));
                return playerId;
            });
    }

    public PlayerGraphResource requireInGoodStanding(PlayerId playerId) {
        PlayerGraphResource node = requireNode(playerId);
        node.requireActive();
        return node;
    }

    public PlayerProfileView profileOf(PlayerCapability player) {
        PlayerAccount account = graphStore.findAccount(player.playerId())
            .orElseThrow(() -> new ResourceNotFound(ResourceRef.of(ResourceKind.PLAYER, player.playerId())));
        return PlayerProfileView.of(account, requireNode(player.playerId()));
    }

    public float collusionWeightBetween(PlayerId first, PlayerId second) {
        return graphStore.findNode(first).map(node -> node.collusionWeightWith(second)).orElse(0f);
    }

    public void recordCollusion(PlayerId suspect, PlayerId peer, float weightDelta, SystemCapability capability) {
        gateway.mutate(nodeAccess(suspect), "recordCollusion", peer, capability,
            (node, otherPlayer, system) -> node.recordCollusion(otherPlayer, weightDelta, gateway.now()));
        gateway.mutate(nodeAccess(peer), "recordCollusion", suspect, capability,
            (node, otherPlayer, system) -> node.recordCollusion(otherPlayer, weightDelta, gateway.now()));
    }

    public PlayerProfileView restrict(PlayerId playerId, String reason, Capability capability) {
        gateway.mutate(nodeAccess(playerId), "restrict", reason, capability,
            (node, restrictionReason, actor) -> node.restrict(restrictionReason, gateway.now()));
        return profileOf(playerId);
    }

    public PlayerProfileView ban(PlayerId playerId, String reason, OperatorCapability operator) {
        gateway.mutate(nodeAccess(playerId), "ban", reason, operator,
            (node, banReason, actor) -> node.ban(banReason, gateway.now()));
        return profileOf(playerId);
    }

    public PlayerProfileView reinstate(PlayerId playerId, OperatorCapability operator) {
        gateway.mutate(nodeAccess(playerId), "reinstate", playerId, operator, (node, ignored, actor) -> node.reinstate());
        return profileOf(playerId);
    }

    public boolean isInGoodStanding(PlayerId playerId) {
        return graphStore.findNode(playerId).map(PlayerGraphResource::isActive).orElse(false);
    }

    public boolean isRestricted(PlayerId playerId) {
        return graphStore.findNode(playerId)
            .map(node -> node.standing() instanceof PlayerStanding.Restricted)
            .orElse(false);
    }

    private void provision(PlayerId playerId, Region region, PlayerOrigin origin, SystemCapability capability,
                           Supplier<PlayerAccount> accountFactory) {
        gateway.create(accountAccess(playerId), "registerPlayer", capability, accountFactory);
        gateway.create(nodeAccess(playerId), "registerPlayer", capability,
            () -> PlayerGraphResource.newcomer(playerId, SkillRating.NEWCOMER, region));
        economyGovernor.openInventory(playerId, origin, capability);
    }

    private PlayerSessionView startPortalSession(PlayerId playerId) {
        return playerSessions.issue(playerId, PlayerOrigin.DIRECT_PORTAL, Optional.empty(), gateway.now().plus(sessionTtl));
    }

    private void requireNotBanned(PlayerId playerId) {
        PlayerGraphResource node = requireNode(playerId);
        if (node.standing() instanceof PlayerStanding.Banned) {
            throw new ConstraintViolation(RuleId.PLAYER_STANDING, playerId + " is banned");
        }
    }

    private PlayerProfileView profileOf(PlayerId playerId) {
        PlayerAccount account = graphStore.findAccount(playerId)
            .orElseThrow(() -> new ResourceNotFound(ResourceRef.of(ResourceKind.PLAYER, playerId)));
        return PlayerProfileView.of(account, requireNode(playerId));
    }

    private PlayerGraphResource requireNode(PlayerId playerId) {
        return graphStore.findNode(playerId)
            .orElseThrow(() -> new ResourceNotFound(ResourceRef.of(ResourceKind.PLAYER, playerId)));
    }

    private static ConstraintViolation invalidLogin() {
        return new ConstraintViolation(RuleId.CREDENTIAL_INVALID, "player id or password is incorrect");
    }

    private ResourceAccess<PlayerGraphResource> nodeAccess(PlayerId playerId) {
        return new ResourceAccess<>(ResourceRef.of(ResourceKind.PLAYER, playerId),
            () -> graphStore.findNode(playerId), graphStore::saveNode);
    }

    private ResourceAccess<PlayerAccount> accountAccess(PlayerId playerId) {
        return new ResourceAccess<>(new ResourceRef(ResourceKind.PLAYER, playerId.value() + "#account"),
            () -> graphStore.findAccount(playerId), graphStore::saveAccount);
    }
}
