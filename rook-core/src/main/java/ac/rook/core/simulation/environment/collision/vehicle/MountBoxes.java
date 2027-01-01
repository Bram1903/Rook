/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision.vehicle;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Area;
import ac.rook.core.math.MutableBox;
import ac.rook.core.simulation.environment.vehicle.VehicleSize;
import ac.rook.core.simulation.tick.position.Location;
import lombok.AccessLevel;
import lombok.Getter;

// where a mount is that may be anywhere within an area, which takes a new scale at the end of its tick
final class MountBoxes {

    @Getter(AccessLevel.PACKAGE)
    private final MutableBox passed = MutableBox.empty();

    @Getter(AccessLevel.PACKAGE)
    private final MutableBox smallest = MutableBox.empty();

    private final MutableBox highest = MutableBox.empty();
    private final Location corner = new Location();

    void set(PossiblePosition within, Area motion, VehicleSize size) {
        corner.position(
                within.minX() + motion.x().min(),
                within.minY() + motion.y().min(),
                within.minZ() + motion.z().min());
        size.box(corner, passed);
        size.smallestBox(corner, smallest);
        corner.position(
                within.maxX() + motion.x().max(),
                within.maxY() + motion.y().max(),
                within.maxZ() + motion.z().max());
        size.box(corner, highest);
        passed.minmax(highest);
        size.smallestBox(corner, highest);
        smallest.intersect(highest);
    }
}
