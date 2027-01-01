/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.server;

import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.PredictedChange;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.block.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

// what the server sent where the client placed something
public final class ServerPlacements {

    private final ServerBlocks serverBlocks;

    public ServerPlacements(ServerBlocks serverBlocks) {
        this.serverBlocks = serverBlocks;
    }

    public boolean placed(List<BlockSummary> placed, Box cells, PossibleBlock @Nullable [] before) {
        PossibleBlock[] now = in(cells);
        for (int cell = 0; cell < now.length; cell++) {
            boolean changed = before == null || !now[cell].equals(before[cell]);
            if (changed && now[cell].matches(ServerPlacements::isOneOf, placed).canBeTrue()) {
                return true;
            }
        }
        return false;
    }

    public boolean unchanged(Box cells, PossibleBlock @Nullable [] before) {
        return before != null && Arrays.equals(before, in(cells));
    }

    public PossibleBlock[] in(Box cells) {
        int sizeX = (int) (cells.maxX() - cells.minX());
        int sizeY = (int) (cells.maxY() - cells.minY());
        int sizeZ = (int) (cells.maxZ() - cells.minZ());
        PossibleBlock[] blocks = new PossibleBlock[sizeX * sizeY * sizeZ];
        for (int index = 0; index < blocks.length; index++) {
            blocks[index] = serverBlocks.at(
                    (int) cells.minX() + index % sizeX,
                    (int) cells.minY() + index / sizeX % sizeY,
                    (int) cells.minZ() + index / (sizeX * sizeY));
        }
        return blocks;
    }

    private static boolean isOneOf(List<BlockSummary> placed, BlockState state) {
        for (int index = 0; index < placed.size(); index++) {
            BlockSummary block = placed.get(index);
            if (block.type().equals(state.type())
                    || PredictedChange.isFluid(block) && !state.fluidState().isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
