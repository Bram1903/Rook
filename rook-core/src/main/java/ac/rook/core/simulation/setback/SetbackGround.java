/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback;

import ac.rook.core.math.MutableBox;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.ServerSurroundings;
import ac.rook.protocol.world.entity.data.field.entity.Pose;

public interface SetbackGround {

    TriState fits(Location at, Pose pose);

    TriState insideBorder(Location at);

    double restingBelow(Location at, double reach);

    MutableBox box(Location at, Pose pose);

    ServerSurroundings surroundings();

    default TriState stands(Location at) {
        return fits(at, Pose.SWIMMING).and(insideBorder(at));
    }
}
