// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 Abhishek Sengar

package com.keystone.domain.arena;

import com.keystone.domain.identity.PlayerId;
import com.keystone.domain.rules.Constraints;
import com.keystone.domain.rules.RuleId;
import com.keystone.domain.ruleset.MatchRules;
import com.keystone.domain.ruleset.VitalityRules;
import com.keystone.domain.ruleset.WeaponRules;

import java.util.Objects;

public record EntityPhysicsState(
    PlayerId playerId,
    Vector3 position,
    Vector3 velocityUnitsPerMs,
    Aim aim,
    ServerTick lastUpdatedTick,
    ServerTick nextAllowedFireTick,
    int healthPoints,
    int ammoInMagazine,
    ServerTick reloadReadyTick,
    int eliminations
) {
    public EntityPhysicsState {
        Objects.requireNonNull(playerId, "playerId required");
        Objects.requireNonNull(position, "position required");
        Objects.requireNonNull(velocityUnitsPerMs, "velocityUnitsPerMs required");
        Objects.requireNonNull(aim, "aim required");
        Objects.requireNonNull(lastUpdatedTick, "lastUpdatedTick required");
        Objects.requireNonNull(nextAllowedFireTick, "nextAllowedFireTick required");
        Objects.requireNonNull(reloadReadyTick, "reloadReadyTick required");
        if (healthPoints < 0 || ammoInMagazine < 0 || eliminations < 0) {
            throw new IllegalArgumentException("health, ammo and eliminations are never negative");
        }
    }

    public static EntityPhysicsState spawn(PlayerId playerId, Vector3 spawnPoint, MatchRules rules) {
        return new EntityPhysicsState(
            playerId, spawnPoint, Vector3.ZERO, Aim.FORWARD,
            ServerTick.ZERO, ServerTick.ZERO,
            rules.limits().vitality().maxHealthPoints(),
            rules.limits().weapon().ammoCapacity(),
            ServerTick.ZERO,
            0);
    }

    public boolean isAlive() {
        return healthPoints > 0;
    }

    public BoundingHitbox hitbox(VitalityRules vitality) {
        return BoundingHitbox.around(position, vitality.hitboxHalfWidth(), vitality.hitboxHalfHeight());
    }

    public EntityPhysicsState applyGravity(MatchRules rules) {
        if (position.y() <= 0f || rules.fallUnitsPerTick() == 0f) {
            return this;
        }
        Vector3 fallen = new Vector3(position.x(), Math.max(0f, position.y() - rules.fallUnitsPerTick()), position.z());
        return withPosition(fallen);
    }

    public EntityPhysicsState applyIntent(ValidatedPlayerIntent intent, ServerTick currentTick, MatchRules rules) {
        Constraints.require(isAlive(), RuleId.ACTOR_ELIMINATED, () -> playerId + " has been eliminated");
        WeaponRules weapon = rules.limits().weapon();
        int readyAmmo = isReloadingAt(currentTick) ? 0 : (ammoInMagazine == 0 ? weapon.ammoCapacity() : ammoInMagazine);
        int ammoAfterIntent = readyAmmo;
        ServerTick nextFireTick = nextAllowedFireTick;
        ServerTick nextReloadTick = reloadReadyTick;

        if (intent.firesWeapon()) {
            requireWeaponReady(currentTick, readyAmmo);
            ammoAfterIntent = readyAmmo - 1;
            nextFireTick = currentTick.plusTicks(weapon.cooldownTicks());
            if (ammoAfterIntent == 0) {
                nextReloadTick = currentTick.plusTicks(weapon.reloadTicks());
            }
        }

        Vector3 displacement = intent.movement().displacement();
        Vector3 movedPosition = rules.limits().layout().confine(position.plus(displacement));
        return new EntityPhysicsState(
            playerId,
            movedPosition,
            displacement.scaledBy(1f / rules.limits().timing().tickDurationMs()),
            intent.aim(),
            currentTick,
            nextFireTick,
            healthPoints,
            ammoAfterIntent,
            nextReloadTick,
            eliminations);
    }

    public EntityPhysicsState withDamageTaken(int damagePoints) {
        return new EntityPhysicsState(
            playerId, position, velocityUnitsPerMs, aim, lastUpdatedTick, nextAllowedFireTick,
            Math.max(0, healthPoints - damagePoints), ammoInMagazine, reloadReadyTick, eliminations);
    }

    public EntityPhysicsState withElimination() {
        return new EntityPhysicsState(
            playerId, position, velocityUnitsPerMs, aim, lastUpdatedTick, nextAllowedFireTick,
            healthPoints, ammoInMagazine, reloadReadyTick, eliminations + 1);
    }

    private boolean isReloadingAt(ServerTick currentTick) {
        return ammoInMagazine == 0 && currentTick.isBefore(reloadReadyTick);
    }

    private void requireWeaponReady(ServerTick currentTick, int readyAmmo) {
        Constraints.require(currentTick.isAtOrAfter(nextAllowedFireTick), RuleId.WEAPON_COOLDOWN,
            () -> "fired at tick %s, weapon ready at tick %s".formatted(currentTick, nextAllowedFireTick));
        Constraints.require(readyAmmo > 0, RuleId.AMMO_AVAILABLE,
            () -> "magazine empty, reload completes at tick " + reloadReadyTick);
    }

    private EntityPhysicsState withPosition(Vector3 newPosition) {
        return new EntityPhysicsState(
            playerId, newPosition, velocityUnitsPerMs, aim, lastUpdatedTick, nextAllowedFireTick,
            healthPoints, ammoInMagazine, reloadReadyTick, eliminations);
    }
}
