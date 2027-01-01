/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.block;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;

public final class PushOut {

    public static final double PUSH = 0.1; // LocalPlayer.moveTowardsClosestSpace

    public void widen(Tick tick, Branch branch) {
        if (!branch.pushedOut()) {
            return;
        }
        Area movement = branch.movement();
        for (Direction side : tick.collision().pushOutSides()) {
            Span axis = side.axis() == Axis.X ? movement.x() : movement.z();
            axis.include(PUSH * (side.stepX() + side.stepZ()));
        }
    }
}
