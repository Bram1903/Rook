/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.ground;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;

public final class LavaUnderfoot {

    private final PacketWorld world;
    private final BlockRange blocks = new BlockRange();

    public LavaUnderfoot(PacketWorld world) {
        this.world = world;
    }

    public TriState atFeet(Location strider) {
        return lava(
                BlockPosition.floor(strider.x()), BlockPosition.floor(strider.y()), BlockPosition.floor(strider.z()));
    }

    // Strider.floatStrider, and the surface it stands on lies half way up in the block
    public boolean mayTouch(MutableBox strider) {
        blocks.set(strider);
        while (blocks.next()) {
            if (lava(blocks.x(), blocks.y(), blocks.z()).canBeTrue()) {
                return true;
            }
        }
        return false;
    }

    private TriState lava(int x, int y, int z) {
        return world.block(x, y, z).matches(LavaUnderfoot::isLava);
    }

    private static boolean isLava(BlockState state) {
        return BlockType.LAVA.equals(state.type());
    }
}
