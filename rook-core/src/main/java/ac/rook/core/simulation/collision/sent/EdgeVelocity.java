/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision.sent;

import ac.rook.core.math.Area;

// Player.maybeBackOffFromEdge shortens the move but not the velocity, so the sent position shows a part of it
public final class EdgeVelocity {

    private static final double MAX_SIDEWAYS = 1.0; // faster than any sneaking player without knockback

    private EdgeVelocity() {}

    public static void widen(Area velocity) {
        velocity.x().add(-MAX_SIDEWAYS, MAX_SIDEWAYS);
        velocity.z().add(-MAX_SIDEWAYS, MAX_SIDEWAYS);
    }
}
