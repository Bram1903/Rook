/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.attachment.passenger;

import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.dimensions.attachment.Seating;

public final class RearingPassenger implements PassengerRule {
    private static final double RAISED = 0.15;
    private static final double MOVED_BACK = -0.7;

    private final DefaultPassenger seat;

    public RearingPassenger(DefaultPassenger seat) {
        this.seat = seat;
    }

    @Override
    public Vector3d point(Seating seating) {
        float standing = seating.context().standingAnimationScale();
        float scale = seating.scale();
        return seat.point(seating).add(Vector3d.of(0.0, RAISED * standing * scale, MOVED_BACK * standing * scale));
    }
}
