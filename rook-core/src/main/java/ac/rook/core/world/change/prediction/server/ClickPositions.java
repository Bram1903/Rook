/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.server;

import ac.rook.core.math.BlockRange;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.world.change.PendingBlocks;
import ac.rook.protocol.geometry.shape.Box;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.jspecify.annotations.Nullable;

// BlockStatePredictionHandler.retainKnownServerState keeps for each block where the player stood at its first click
public final class ClickPositions {

    private final Long2ObjectOpenHashMap<Clicked> clicked = new Long2ObjectOpenHashMap<>();
    private final BlockRange range = new BlockRange();

    public void add(Box blocks, Positions positions) {
        double x = positions.startX();
        double y = positions.startY();
        double z = positions.startZ();
        Box from = Box.of(x, y, z, x, y, z);
        startBlocks(blocks);
        while (range.next()) {
            long position = PendingBlocks.position(range.x(), range.y(), range.z());
            Clicked block = clicked.get(position);
            if (block == null) {
                block = new Clicked(from);
                clicked.put(position, block);
            }
            block.click(from);
        }
    }

    public void include(Box blocks, Box from) {
        startBlocks(blocks);
        while (range.next()) {
            Clicked block = clicked.get(PendingBlocks.position(range.x(), range.y(), range.z()));
            if (block != null) {
                block.from = block.from.minmax(from);
            }
        }
    }

    public void remove(Box blocks) {
        startBlocks(blocks);
        while (range.next()) {
            long position = PendingBlocks.position(range.x(), range.y(), range.z());
            if (clicked.get(position).removeClick()) {
                clicked.remove(position);
            }
        }
    }

    public void clear() {
        clicked.clear();
    }

    @Nullable
    public Box at(int x, int y, int z) {
        Clicked block = clicked.get(PendingBlocks.position(x, y, z));
        return block == null ? null : block.from;
    }

    private void startBlocks(Box blocks) {
        range.set(
                blocks.minX(),
                blocks.minY(),
                blocks.minZ(),
                blocks.maxX() - 1.0,
                blocks.maxY() - 1.0,
                blocks.maxZ() - 1.0);
    }

    private static final class Clicked {

        private Box from;
        private int clicks;

        Clicked(Box from) {
            this.from = from;
        }

        void click(Box from) {
            clicks++;
            if (!this.from.equals(from)) {
                this.from = this.from.minmax(from);
            }
        }

        boolean removeClick() {
            clicks--;
            return clicks == 0;
        }
    }
}
