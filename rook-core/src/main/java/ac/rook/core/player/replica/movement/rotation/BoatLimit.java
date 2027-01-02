/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.rotation;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.position.YawRange;
import ac.rook.core.math.Degrees;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.EntityTypeTags;

final class BoatLimit {

    private static final float MAX_ROTATION = 105.0F; // AbstractBoat.clampRotation
    private static final double PACKED_YAW = 360.0 / 256.0; // Mth.packDegrees
    private static final float MAX_WRAP = 540.0F;
    private static final int ROUNDINGS = 4;

    private final Vehicle vehicle;
    private final ProtocolUser user;
    private final YawRange yaws = new YawRange();

    BoatLimit(Vehicle vehicle, ProtocolUser user) {
        this.vehicle = vehicle;
        this.user = user;
    }

    double excess(float yaw, long tick) {
        TrackedEntity boat = vehicle.certainlyRidden();
        if (boat == null || !boat.boat() || vehicle.updates().count() > 0 || rotatesFreely()) {
            return 0.0;
        }
        boolean mayDrive = boat.riding().mayBeDrivenByPlayer();
        if (mayDrive) {
            yaws.set(boat.position().yaws(tick));
        } else {
            boat.position().previousRiderYaws(tick, yaws);
        }
        double excess = yaws.distance(yaw) - MAX_ROTATION - (mayDrive ? 0.0 : PACKED_YAW);
        return excess > rounding(yaw) ? excess : 0.0;
    }

    private boolean rotatesFreely() {
        return user.data()
                .registry(Registries.ENTITY_TYPE)
                .tag(EntityTypeTags.CAN_TURN_IN_BOATS)
                .contains(EntityType.PLAYER);
    }

    private double rounding(float yaw) {
        double largest = Math.max(Math.abs(yaw), Math.max(Math.abs(yaws.from()), Math.abs(yaws.to())));
        return ROUNDINGS * Degrees.rounding((float) largest + MAX_WRAP);
    }
}
