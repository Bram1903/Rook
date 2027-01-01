/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid;

import ac.rook.core.math.MutableBox;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

final class LoadedChunks {

    private static final int MARGIN = 1; // EntityFluidInteraction.update from 26.1
    private static final double INSIDE = 0.001; // Entity.getFluidInteractionBox

    private final PacketWorld world;
    private final boolean readsLoaded;

    LoadedChunks(PacketWorld world, Protocol protocol) {
        this.world = world;
        this.readsLoaded = protocol.isAtLeast(Release.V26_1);
    }

    TriState find(MutableBox box) {
        if (!readsLoaded) {
            return TriState.TRUE; // ClientLevel.hasChunk is always true
        }
        return world.hasChunksAt(
                BlockPosition.floor(box.minX() + INSIDE) - MARGIN,
                BlockPosition.floor(box.minZ() + INSIDE) - MARGIN,
                ceil(box.maxX() - INSIDE) - 1 + MARGIN,
                ceil(box.maxZ() - INSIDE) - 1 + MARGIN);
    }

    private static int ceil(double value) {
        return (int) Math.ceil(value);
    }
}
