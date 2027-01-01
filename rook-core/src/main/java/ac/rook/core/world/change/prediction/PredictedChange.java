/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction;

import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.change.prediction.server.UsedBlock;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

public record PredictedChange(
        Box changed,
        Box cells,
        List<BlockSummary> blocks,
        @Nullable UsedBlock used,
        boolean cellsSent,
        boolean broken) {

    private static final Set<BlockType> ON_WATER =
            Set.of(BlockType.LILY_PAD, BlockType.FROGSPAWN); // PlaceOnWaterBlockItem.use

    private static final Set<BlockType> FLUIDS = Set.of(BlockType.WATER, BlockType.LAVA);

    public static PredictedChange at(Box changed, Box cells, List<BlockSummary> blocks) {
        return new PredictedChange(changed, cells, blocks, null, true, false);
    }

    public PredictedChange using(UsedBlock block) {
        return new PredictedChange(changed, cells, blocks, block, cellsSent, broken);
    }

    public static PredictedChange changedOnly(Box changed) {
        return new PredictedChange(changed, changed, List.of(), null, true, false);
    }

    public static PredictedChange broken(Box cell) {
        return new PredictedChange(cell, cell, List.of(), null, true, true);
    }

    public static PredictedChange alongLook(Box cells, List<BlockSummary> blocks) {
        return new PredictedChange(cells, cells, blocks, null, false, false);
    }

    public static boolean isFluid(BlockSummary block) {
        return FLUIDS.contains(block.type());
    }

    public static boolean isOnWater(BlockSummary block) {
        return ON_WATER.contains(block.type());
    }

    boolean setsAt(int x, int y, int z) {
        return changed.contains(x, y, z);
    }

    boolean placesAt(int x, int y, int z) {
        return !blocks.isEmpty() && cells.contains(x, y, z);
    }

    boolean mayUpdateShape() {
        for (BlockSummary block : blocks) {
            if (block.updatesShape()) {
                return true;
            }
        }
        return false;
    }

    boolean mayBeStoodOn() {
        return !blocks.isEmpty() && (cellsSent || anyOnWater());
    }

    boolean mayBeDenied() {
        return mayBeStoodOn() || anyFluid();
    }

    boolean anyFluid() {
        for (BlockSummary block : blocks) {
            if (isFluid(block)) {
                return true;
            }
        }
        return false;
    }

    private boolean anyOnWater() {
        for (BlockSummary block : blocks) {
            if (isOnWater(block)) {
                return true;
            }
        }
        return false;
    }
}
