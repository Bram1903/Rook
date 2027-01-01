/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change;

import ac.rook.core.math.BlockRange;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.ShapeUpdate;
import ac.rook.core.world.chunk.Chunk;
import ac.rook.core.world.chunk.ClientChunks;
import ac.rook.core.world.chunk.Section;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.block.property.BlockProperty;

// BlockBehaviour.updateShape on the client, which the server sends nothing of
public final class ShapeUpdates {

    private static final Direction[] SIDES = Direction.values();
    private static final int EVERY_SIDE =
            (1 << SIDES.length) - 1; // WallBlock.shouldRaisePost, by the wall above it too

    private final Transactions transactions;
    private final ClientChunks chunks;
    private final BlockKinds kinds;

    public ShapeUpdates(Transactions transactions, ClientChunks chunks, BlockKinds kinds) {
        this.transactions = transactions;
        this.chunks = chunks;
        this.kinds = kinds;
    }

    // LivingEntity.stopSleeping sets a block that is a bed, and some beds break
    public void leaveBed(int x, int y, int z) {
        Runnable leave = () -> {
            if (!mayBeBed(x, y, z)) {
                return;
            }
            Box bed = new Box(x, y, z, x + 1.0, y + 1.0, z + 1.0);
            updateShapes(around(bed), bed);
        };
        transactions.queueToPrePing(leave);
        transactions.queueToPostPing(leave);
    }

    public void updateLine(Box line) {
        BlockRange blocks = new BlockRange()
                .set(line.minX(), line.minY(), line.minZ(), line.maxX() - 1.0, line.maxY() - 1.0, line.maxZ() - 1.0);
        while (blocks.next()) {
            Chunk chunk = chunks.chunk(blocks.x() >> 4, blocks.z() >> 4);
            Section section = chunk == null ? null : chunk.section(blocks.y() >> 4);
            int stateId = section == null ? Section.UNKNOWN : section.stateId(blocks.x(), blocks.y(), blocks.z());
            if (stateId != Section.UNKNOWN && kinds.mayUpdateShape(stateId) && kinds.unchangedByUpdate(stateId)) {
                chunk.setUnknown(blocks.x(), blocks.y(), blocks.z(), kinds.updated(stateId, EVERY_SIDE), kinds);
            }
        }
    }

    public void updateShapes(Box cells) {
        BlockRange blocks = around(cells);
        Runnable update = () -> updateShapes(blocks, cells);
        transactions.queueToPrePing(update);
        transactions.queueToPostPing(update);
    }

    private static BlockRange around(Box cells) {
        return new BlockRange()
                .set(
                        cells.minX() - 1.0,
                        cells.minY() - 1.0,
                        cells.minZ() - 1.0,
                        Math.ceil(cells.maxX()),
                        Math.ceil(cells.maxY()),
                        Math.ceil(cells.maxZ()));
    }

    private boolean mayBeBed(int x, int y, int z) {
        for (Chunk chunk = chunks.chunk(x >> 4, z >> 4); chunk != null; chunk = chunk.replaced()) {
            Section section = chunk.section(y >> 4);
            int stateId = section == null ? Section.UNKNOWN : section.stateId(x, y, z);
            if (stateId == Section.UNKNOWN
                    || BlockKinds.isBed(kinds.certain(stateId).state().type())) {
                return true;
            }
        }
        return false;
    }

    private void updateShapes(BlockRange blocks, Box cells) {
        BlockRange within = new BlockRange();
        for (int chunkX = blocks.minX() >> 4; chunkX <= blocks.maxX() >> 4; chunkX++) {
            for (int chunkZ = blocks.minZ() >> 4; chunkZ <= blocks.maxZ() >> 4; chunkZ++) {
                for (Chunk chunk = chunks.chunk(chunkX, chunkZ); chunk != null; chunk = chunk.replaced()) {
                    updateShapes(chunk, within.withinChunk(blocks, chunkX, chunkZ), cells);
                }
            }
        }
    }

    private void updateShapes(Chunk chunk, BlockRange blocks, Box cells) {
        BlockRange within = new BlockRange();
        for (int sectionY = blocks.minY() >> 4; sectionY <= blocks.maxY() >> 4; sectionY++) {
            Section section = chunk.section(sectionY);
            if (section == null || !section.maybeHas(BlockKind.UPDATES_SHAPE.bit())) {
                continue;
            }
            within.withinSection(blocks, sectionY);
            while (within.next()) {
                updateShape(chunk, within.x(), within.y(), within.z(), cells);
            }
        }
    }

    private void updateShape(Chunk chunk, int x, int y, int z, Box cells) {
        Section section = chunk.section(y >> 4);
        int stateId = section == null ? Section.UNKNOWN : section.stateId(x, y, z);
        boolean moved = isWithin(cells, x, y, z);
        ShapeUpdate before =
                stateId == Section.UNKNOWN ? chunk.unknownBlock(x, y, z).shapeUpdate() : null;
        int sent = before == null ? stateId : before.stateId();
        if (sent == Section.UNKNOWN || !kinds.mayUpdateShape(sent)) {
            return;
        }
        if (moved || !kinds.unchangedByUpdate(sent)) {
            chunk.setUnknown(x, y, z, kinds.updated(sent), kinds);
            return;
        }
        int sidesBefore = before == null ? 0 : before.sides();
        boolean wall = kinds.state(sent).has(BlockProperty.NORTH_WALL);
        int sides = sidesBefore | (wall ? EVERY_SIDE : sides(cells, x, y, z));
        if (sides != sidesBefore) {
            chunk.setUnknown(x, y, z, kinds.updated(sent, sides), kinds);
        }
    }

    private static int sides(Box cells, int x, int y, int z) {
        int sides = 0;
        for (Direction side : SIDES) {
            if (isWithin(cells, x + side.stepX(), y + side.stepY(), z + side.stepZ())) {
                sides |= 1 << side.ordinal();
            }
        }
        return sides;
    }

    private static boolean isWithin(Box cells, int x, int y, int z) {
        return x >= cells.minX()
                && x < cells.maxX()
                && y >= cells.minY()
                && y < cells.maxY()
                && z >= cells.minZ()
                && z < cells.maxZ();
    }
}
