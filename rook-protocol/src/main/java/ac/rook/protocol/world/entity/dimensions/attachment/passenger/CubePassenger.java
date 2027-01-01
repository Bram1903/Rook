/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.attachment.passenger;

import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.dimensions.attachment.Seating;

public final class CubePassenger implements PassengerRule {
    private static final double SINK_PER_SIZE = 0.015625;

    @Override
    public Vector3d point(Seating seating) {
        return Vector3d.of(
                0.0,
                seating.dimensions().height()
                        - SINK_PER_SIZE * seating.context().size() * seating.scale(),
                0.0);
    }
}
