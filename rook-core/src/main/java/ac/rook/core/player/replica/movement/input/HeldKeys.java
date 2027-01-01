/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.input;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;

// LocalPlayer.tick sends the keys. A client that loads a level, or rides a vehicle in a chunk it does not have, never
// gets there, and the keys a screen released stay down here
public final class HeldKeys {

    private static final double VEHICLE_REACH = 2.0; // farther than any seat is from its vehicle's middle

    private HeldKeys() {}

    public static boolean certain(RookPlayer player) {
        return player.clientLoad().loaded().isTrue() && ticks(player);
    }

    private static boolean ticks(RookPlayer player) {
        PossiblePosition seat = player.vehicle().seat(player.ticks().count());
        if (seat == null) {
            return true;
        }
        Box around = seat.toBox();
        return player.world()
                .hasChunksAt(
                        BlockPosition.floor(around.minX() - VEHICLE_REACH),
                        BlockPosition.floor(around.minZ() - VEHICLE_REACH),
                        BlockPosition.floor(around.maxX() + VEHICLE_REACH),
                        BlockPosition.floor(around.maxZ() + VEHICLE_REACH))
                .isTrue();
    }
}
