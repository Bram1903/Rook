/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.attachment.passenger;

import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.dimensions.attachment.Seating;

public final class BoatPassenger implements PassengerRule {
    private static final float DRIVER = 0.2F;
    private static final float BEHIND = -0.6F;
    private static final float ANIMAL = 0.2F;
    private static final float RAFT_RIDE_HEIGHT = 0.8888889F;
    private static final float BOAT_RIDE_HEIGHT = 3.0F;

    private final float alone;
    private final boolean raft;

    public BoatPassenger(float alone, boolean raft) {
        this.alone = alone;
        this.raft = raft;
    }

    @Override
    public Vector3d point(Seating seating) {
        float offset = alone;
        if (seating.seat().count() > 1) {
            offset = seating.seat().index() == 0 ? DRIVER : BEHIND;
            if (seating.animal()) {
                offset += ANIMAL;
            }
        }
        float height = seating.dimensions().height();
        double rideHeight = raft ? height * RAFT_RIDE_HEIGHT : height / BOAT_RIDE_HEIGHT;
        return Vector3d.of(0.0, rideHeight, offset);
    }
}
