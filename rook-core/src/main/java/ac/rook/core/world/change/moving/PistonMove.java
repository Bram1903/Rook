/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.moving;

import ac.rook.core.math.Span;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.Box;

record PistonMove(Box blocks, Direction facing, boolean extending, boolean mayMoveSlime) {

    private static final double MAX_PUSH = 0.51; // Entity.applyPistonMovementRestriction

    void pushOn(Displacement into) {
        Span along = into.along(facing.axis());
        double push = MAX_PUSH * (facing.stepX() + facing.stepY() + facing.stepZ());
        along.include(push);
        if (!extending) {
            along.include(-push);
        }
    }
}
