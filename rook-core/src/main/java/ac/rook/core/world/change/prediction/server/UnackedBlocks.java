/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.server;

import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.BlockSummaries;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.change.PendingBlocks;
import ac.rook.core.world.change.prediction.PredictedChange;
import ac.rook.protocol.world.block.BlockState;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.jspecify.annotations.Nullable;

// BlockStatePredictionHandler.updateKnownServerState: a block the client changed stays what it was until the ack, also
// where the server sent another
public final class UnackedBlocks {

    private final Long2ObjectOpenHashMap<UnackedBlock> blocks = new Long2ObjectOpenHashMap<>();

    public void replaced(int x, int y, int z, BlockState replaced, BlockSummary before, int newestSequence) {
        boolean replaceable = BlockSummaries.mayBeReplaced(replaced);
        boolean mayStay = !PredictedChange.isFluid(before)
                && (before.updatesShape()
                        || before.mayBe(BlockKind.FLUID.bit())
                        || BlockKinds.lightsWhenTouched(replaced));
        if (mayStay || replaceable) {
            UnackedBlock block = new UnackedBlock(mayStay ? before : null, replaceable, newestSequence);
            blocks.merge(PendingBlocks.position(x, y, z), block, UnackedBlock::extend);
        }
    }

    public void acked(int sequence) {
        if (!blocks.isEmpty()) {
            blocks.values().removeIf(block -> block.sequence <= sequence);
        }
    }

    public void clear() {
        blocks.clear();
    }

    @Nullable
    public BlockSummary at(int x, int y, int z) {
        UnackedBlock block = blocks.isEmpty() ? null : blocks.get(PendingBlocks.position(x, y, z));
        return block == null ? null : block.before;
    }

    // whether a click may have placed a block there before the server sent another
    public boolean replaceable(int x, int y, int z) {
        UnackedBlock block = blocks.isEmpty() ? null : blocks.get(PendingBlocks.position(x, y, z));
        return block != null && block.replaceable;
    }

    private record UnackedBlock(@Nullable BlockSummary before, boolean replaceable, int sequence) {

        // what stood there first ends with its own click, or clicking on would keep it for good
        UnackedBlock extend(UnackedBlock newer) {
            boolean placedLater = replaceable && before == null;
            return placedLater ? new UnackedBlock(null, true, newer.sequence) : this;
        }
    }
}
