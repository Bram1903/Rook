/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.flight;

import ac.rook.core.entity.PickableTypes;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.entity.EntityType;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.Objects;
import java.util.Set;

// AbstractHurtingProjectile
public final class Flight {

    private static final Set<EntityType> FIREBALLS =
            Set.of(EntityType.FIREBALL, EntityType.SMALL_FIREBALL, EntityType.DRAGON_FIREBALL);
    private static final Set<EntityType> WIND_CHARGES = Set.of(EntityType.WIND_CHARGE, EntityType.BREEZE_WIND_CHARGE);

    private static final double FIREBALL_INERTIA = 0.95F; // AbstractHurtingProjectile.getInertia
    private static final double WIND_CHARGE_INERTIA = 1.0F; // AbstractWindCharge.getInertia
    private static final double FIREBALL_POWER = 0.1; // AbstractHurtingProjectile.accelerationPower

    private static final double WIND_CHARGE_BELOW = 0.15F; // AbstractWindCharge.makeBoundingBox

    private static final int NO_OWNER = 0; // vanilla sends 0 for a projectile without an owner
    private static final double DEFLECT_SPEED = 1.0; // ProjectileDeflection.AIM_DEFLECT

    private final FlightPath path;
    private final int id;

    @Getter(AccessLevel.PACKAGE)
    private final int ownerId;

    @Getter(AccessLevel.PACKAGE)
    private final boolean windCharge;

    @Getter(AccessLevel.PACKAGE)
    private final double inertia;

    @Getter(AccessLevel.PACKAGE)
    private final double firstPower;

    private final boolean redirectable;

    private boolean mayHaveLeftOwner;

    @Getter
    private double maxSpeed;

    public Flight(EntityType type, AddEntity added, FlightPath path, GameData data) {
        this.path = path;
        this.id = added.entityId();
        this.ownerId = Objects.requireNonNullElse(added.ownerId(), NO_OWNER);
        this.windCharge = WIND_CHARGES.contains(type);
        this.inertia = windCharge ? WIND_CHARGE_INERTIA : FIREBALL_INERTIA;
        this.firstPower = windCharge ? 0.0 : FIREBALL_POWER;
        this.redirectable = PickableTypes.redirectable(type, data);
        this.mayHaveLeftOwner = !path.exists(ownerId);
    }

    public static boolean flies(EntityType type) {
        return FIREBALLS.contains(type) || WIND_CHARGES.contains(type);
    }

    public boolean rotatedByPlayer() {
        if (redirectable) {
            updateMaxSpeed(DEFLECT_SPEED);
        }
        return redirectable;
    }

    double below() {
        return windCharge ? WIND_CHARGE_BELOW : 0.0;
    }

    void updateMaxSpeed(double speed) {
        maxSpeed = Math.max(maxSpeed, speed);
    }

    boolean isFree(PossiblePosition from, double x, double y, double z) {
        return path.isFree(this, from, x, y, z);
    }

    // Projectile.checkLeftOwner, at the end of its tick
    void moved(PossiblePosition to) {
        mayHaveLeftOwner |= path.mayHaveLeftPlayer(this, to);
    }

    // Projectile.canHitEntity, an owner only once it has left them
    boolean mayHit(TrackedEntity entity) {
        boolean passesThrough = windCharge
                && (WIND_CHARGES.contains(entity.type()) || entity.type().equals(EntityType.END_CRYSTAL));
        boolean self = entity.id() == id;
        return !self && !passesThrough && PickableTypes.maybe(entity.type()) && mayHit(entity.id());
    }

    boolean mayHit(int entityId) {
        return mayHaveLeftOwner || entityId != ownerId;
    }

    void mayHaveLeftOwner() {
        mayHaveLeftOwner = true;
    }
}
