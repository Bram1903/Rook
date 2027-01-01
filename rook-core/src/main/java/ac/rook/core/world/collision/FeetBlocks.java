/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision;

import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.protocol.geometry.position.BlockPosition;

public final class FeetBlocks {

    private FeetBlocks() {}

    public static TriState match(double x, double y, double z, Cell cell) {
        return match(x, y, z, SentPosition.THRESHOLD, cell);
    }

    public static TriState match(double x, double y, double z, double error, Cell cell) {
        boolean mayMatch = false;
        boolean mayNotMatch = false;
        for (int cellX = BlockPosition.floor(x - error); cellX <= BlockPosition.floor(x + error); cellX++) {
            for (int cellY = BlockPosition.floor(y - error); cellY <= BlockPosition.floor(y + error); cellY++) {
                for (int cellZ = BlockPosition.floor(z - error); cellZ <= BlockPosition.floor(z + error); cellZ++) {
                    TriState matches = cell.matches(cellX, cellY, cellZ);
                    mayMatch |= matches.canBeTrue();
                    mayNotMatch |= matches.canBeFalse();
                }
            }
        }
        return mayMatch && mayNotMatch ? TriState.UNKNOWN : TriState.of(mayMatch);
    }

    public static TriState mayHold(PacketWorld world, double x, double y, double z, BlockKind kind) {
        return world.query()
                .box(x, y, z, x, y, z)
                .expand(SentPosition.THRESHOLD)
                .containsAny(kind)
                .result();
    }

    @FunctionalInterface
    public interface Cell {

        TriState matches(int x, int y, int z);
    }
}
