/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position;

import ac.rook.core.entity.dimensions.TrackedDimensions;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.world.PacketWorld;
import ac.rook.protocol.geometry.position.BlockPosition;

public final class EntitySurroundings {

    private final PacketWorld world;
    private final PossiblePosition pistonArea = new PossiblePosition();

    public EntitySurroundings(PacketWorld world) {
        this.world = world;
    }

    public boolean chunkMayBeUnloaded(PossiblePosition at) {
        return world.hasChunksAt(
                        BlockPosition.floor(at.minX()),
                        BlockPosition.floor(at.minZ()),
                        BlockPosition.floor(at.maxX()),
                        BlockPosition.floor(at.maxZ()))
                .canBeFalse();
    }

    public boolean anyPiston() {
        return world.moving().anyPiston();
    }

    public boolean pistonMayPush(PossiblePosition bounds, TrackedDimensions dimensions) {
        PossiblePosition area = dimensions.largestBox(bounds, EntityPosition.PISTON_PUSH, pistonArea);
        return world.moving()
                .pistonNear(area.minX(), area.minY(), area.minZ(), area.maxX(), area.maxY(), area.maxZ())
                .canBeTrue();
    }
}
