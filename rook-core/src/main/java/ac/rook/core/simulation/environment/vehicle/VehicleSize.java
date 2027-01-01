/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.dimensions.TrackedDimensions;
import ac.rook.core.math.MutableBox;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.protocol.geometry.shape.Box;

public final class VehicleSize {

    private final MutableBox largest = MutableBox.empty();
    private final MutableBox smallest = MutableBox.empty();

    void update(TrackedEntity vehicle) {
        TrackedDimensions dimensions = vehicle.dimensions();
        largest.set(dimensions.box(0));
        smallest.set(largest);
        for (int index = 1; index < dimensions.sizeCount(); index++) {
            Box box = dimensions.box(index);
            largest.minmax(box);
            smallest.intersect(box);
        }
    }

    public double height() {
        return largest.maxY();
    }

    public MutableBox box(Location at, MutableBox into) {
        return into.set(largest).move(at.x(), at.y(), at.z());
    }

    public MutableBox smallestBox(Location at, MutableBox into) {
        return into.set(smallest).move(at.x(), at.y(), at.z());
    }
}
