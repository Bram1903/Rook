/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.math.MutableBox;
import ac.rook.core.simulation.setback.SetbackGround;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.ServerSurroundings;
import ac.rook.protocol.world.entity.data.field.entity.Pose;

// ground at every height
public record Everywhere() implements SetbackGround {

    @Override
    public TriState fits(Location at, Pose pose) {
        return TriState.TRUE;
    }

    @Override
    public TriState insideBorder(Location at) {
        return TriState.TRUE;
    }

    @Override
    public double restingBelow(Location at, double reach) {
        return Double.NaN;
    }

    @Override
    public MutableBox box(Location at, Pose pose) {
        return MutableBox.of(at.x() - 0.3, at.y(), at.z() - 0.3, at.x() + 0.3, at.y() + 1.8, at.z() + 0.3);
    }

    @Override
    public ServerSurroundings surroundings() {
        throw new UnsupportedOperationException("nothing is thrown here");
    }
}
