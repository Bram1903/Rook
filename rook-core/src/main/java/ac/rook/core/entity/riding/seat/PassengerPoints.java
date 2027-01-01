/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.riding.seat;

import ac.rook.protocol.world.entity.EntityType;

public interface PassengerPoints {

    EntityType type();

    long version();

    void includeVehicleAttachments(float vehicleWidth, SeatOffset into);
}
