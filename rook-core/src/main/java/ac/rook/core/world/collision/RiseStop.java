/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.protocol.geometry.direction.Axis;
import lombok.RequiredArgsConstructor;

// Entity.collide takes the longer way of a rise and the ground. A rise that clears a low collider this way may be
// stopped beside it, where the ground beside it is free
@RequiredArgsConstructor
public final class RiseStop {

    private final Axis over;
    private boolean stops;
    private boolean mayEndAhead;

    public void clear() {
        stops = false;
        mayEndAhead = false;
    }

    public void include(boolean mayEndAhead) {
        this.stops = true;
        this.mayEndAhead |= mayEndAhead;
    }

    public boolean mayBeShorter(Area movement, double movedOnGround) {
        if (!stops) {
            return false;
        }
        Span ahead = over == Axis.X ? movement.x() : movement.z();
        Span beside = over == Axis.X ? movement.z() : movement.x();
        double longest = Math.max(Math.abs(ahead.min()), Math.abs(ahead.max()));
        boolean mayMoveAheadFirst = longest >= beside.distanceTo(0.0); // Direction.axisStepOrder
        return mayMoveAheadFirst && (mayEndAhead || ahead.distanceTo(0.0) < movedOnGround);
    }
}
