/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.attachment.passenger;

import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.dimensions.attachment.Seating;

public final class MinecartPassenger implements PassengerRule {
    private static final Vector3d LOWERED_PASSENGER_ATTACHMENT = Vector3d.of(0.0, 0.0, 0.0);

    private final DefaultPassenger seat;

    public MinecartPassenger(DefaultPassenger seat) {
        this.seat = seat;
    }

    @Override
    public Vector3d point(Seating seating) {
        EntityType passenger = seating.seat().passenger();
        return passenger.equals(EntityType.VILLAGER) || passenger.equals(EntityType.WANDERING_TRADER)
                ? LOWERED_PASSENGER_ATTACHMENT
                : seat.point(seating);
    }
}
