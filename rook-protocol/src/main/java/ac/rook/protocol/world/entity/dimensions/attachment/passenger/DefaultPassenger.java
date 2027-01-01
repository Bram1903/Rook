/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions.attachment.passenger;

import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.dimensions.attachment.Seating;

public final class DefaultPassenger implements PassengerRule {

    @Override
    public Vector3d point(Seating seating) {
        return seating.attachments().passenger(seating.seat().index());
    }
}
