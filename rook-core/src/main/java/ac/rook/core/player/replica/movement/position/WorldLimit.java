/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.position;

// ServerGamePacketListenerImpl.clampHorizontal, clampVertical: the server takes a position no further out than this
public final class WorldLimit {

    private static final double HORIZONTAL = 3.0E7;
    private static final double VERTICAL = 2.0E7;

    private WorldLimit() {}

    public static double horizontal(double value) {
        return Math.clamp(value, -HORIZONTAL, HORIZONTAL);
    }

    public static double vertical(double value) {
        return Math.clamp(value, -VERTICAL, VERTICAL);
    }
}
