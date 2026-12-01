// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.web;

import com.keystone.domain.capability.PlayerCapability;
import com.keystone.domain.identity.TradeId;
import com.keystone.domain.identity.VerdictId;
import com.keystone.governor.anticheat.AntiCheatGovernor;
import com.keystone.governor.anticheat.PlayerVerdictView;
import com.keystone.governor.economy.EconomyLedgerGovernor;
import com.keystone.governor.economy.InventoryView;
import com.keystone.governor.economy.TradeView;
import com.keystone.governor.social.PlayerProfileView;
import com.keystone.governor.social.PlayerSessionView;
import com.keystone.governor.social.SocialGraphGovernor;
import com.keystone.web.request.PlayerLoginRequest;
import com.keystone.web.request.PlayerRegistrationRequest;
import com.keystone.web.request.TradeRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class PlayerController {
    private final SocialGraphGovernor socialGovernor;
    private final EconomyLedgerGovernor economyGovernor;
    private final AntiCheatGovernor antiCheatGovernor;

    public PlayerController(SocialGraphGovernor socialGovernor, EconomyLedgerGovernor economyGovernor, AntiCheatGovernor antiCheatGovernor) {
        this.socialGovernor = socialGovernor;
        this.economyGovernor = economyGovernor;
        this.antiCheatGovernor = antiCheatGovernor;
    }

    @PostMapping("/players")
    @ResponseStatus(HttpStatus.CREATED)
    public PlayerSessionView register(@RequestBody PlayerRegistrationRequest request) {
        return socialGovernor.registerPortalPlayer(request.liftDisplayName(), request.password(), request.liftRegion());
    }

    @PostMapping("/players/sessions")
    public PlayerSessionView login(@RequestBody PlayerLoginRequest request) {
        return socialGovernor.loginPortalPlayer(request.liftPlayerId(), request.password());
    }

    @GetMapping("/players/me")
    public PlayerProfileView profile(PlayerCapability player) {
        return socialGovernor.profileOf(player);
    }

    @GetMapping("/players/me/inventory")
    public InventoryView inventory(PlayerCapability player) {
        return economyGovernor.inventoryOf(player);
    }

    @GetMapping("/players/me/verdicts")
    public List<PlayerVerdictView> verdicts(PlayerCapability player) {
        return antiCheatGovernor.verdictsOf(player);
    }

    @PostMapping("/players/me/verdicts/{verdictId}/appeal")
    public PlayerVerdictView appeal(PlayerCapability player, @PathVariable String verdictId) {
        return antiCheatGovernor.requestAppeal(player, VerdictId.of(verdictId));
    }

    @GetMapping("/trades")
    public List<TradeView> trades(PlayerCapability player) {
        return economyGovernor.tradesOf(player);
    }

    @PostMapping("/trades")
    @ResponseStatus(HttpStatus.CREATED)
    public TradeView openTrade(PlayerCapability player, @RequestBody TradeRequest request) {
        return economyGovernor.openTrade(player, request.lift());
    }

    @PostMapping("/trades/{tradeId}/accept")
    public TradeView acceptTrade(PlayerCapability player, @PathVariable String tradeId) {
        return economyGovernor.acceptTrade(player, TradeId.of(tradeId));
    }

    @PostMapping("/trades/{tradeId}/cancel")
    public TradeView cancelTrade(PlayerCapability player, @PathVariable String tradeId) {
        return economyGovernor.cancelTrade(player, TradeId.of(tradeId));
    }
}
