/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.push;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.query.WorldQuery;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.level.material.Fluid;
import ac.rook.protocol.world.level.material.FluidState;

import java.util.function.Predicate;

public final class GeyserQuery {

    private static final int MAX_WATER = 4; // PotentSulfurBlock.ALLOWED_WATER_BLOCKS_ABOVE
    private static final int HEIGHT_PER_WATER = 6; // PotentSulfurBlockEntity.getUnobstructedBlockCount
    private static final int MAX_LAUNCH_HEIGHT = 1 + HEIGHT_PER_WATER * MAX_WATER;

    private final PacketWorld world;
    private final BlockRange blocks = new BlockRange();

    public GeyserQuery(PacketWorld world) {
        this.world = world;
    }

    // PotentSulfurBlockEntity.LAUNCH_ENTITY_TICKER
    public int count(MutableBox box) {
        double minY = Math.floor(box.minY()) - MAX_LAUNCH_HEIGHT;
        double maxY = Math.ceil(box.maxY());
        WorldQuery below = world.query().box(box.minX(), minY, box.minZ(), box.maxX(), maxY, box.maxZ());
        if (below.containsAny(BlockKind.GEYSER).result().isFalse()) {
            return 0;
        }
        int geysers = 0;
        blocks.set(
                box.minX() - SentPosition.THRESHOLD,
                minY,
                box.minZ() - SentPosition.THRESHOLD,
                box.maxX() + SentPosition.THRESHOLD,
                maxY - 1.0,
                box.maxZ() + SentPosition.THRESHOLD);
        while (blocks.next()) {
            int x = blocks.x();
            int y = blocks.y();
            int z = blocks.z();
            if (world.serverMayHave(BlockKind.GEYSER, x, y, z) && mayLaunch(x, y, z, box)) {
                geysers++;
            }
        }
        return geysers;
    }

    private boolean mayLaunch(int x, int y, int z, MutableBox box) {
        int water = 0;
        while (water < MAX_WATER && mayBe(GeyserQuery::isWaterSource, x, y + water + 1, z)) {
            water++;
        }
        int height = 0;
        while (height < HEIGHT_PER_WATER * water && mayBe(GeyserQuery::isPassable, x, y + height + 1, z)) {
            height++;
        }
        double bottom = y + Math.min(height, 1);
        double top = y + 1 + Math.max(height, 1);
        return box.maxY() + SentPosition.THRESHOLD > bottom && box.minY() - SentPosition.THRESHOLD < top;
    }

    private boolean mayBe(Predicate<BlockState> condition, int x, int y, int z) {
        return world.block(x, y, z).matches(condition).canBeTrue();
    }

    private static boolean isWaterSource(BlockState state) {
        FluidState fluid = state.fluidState();
        return fluid.isSource() && Fluid.WATER.equals(fluid.type());
    }

    // PotentSulfurBlockEntity.isGeyserPassableBlock
    private static boolean isPassable(BlockState state) {
        Shape collision = state.collisionShape();
        return collision == null || collision.isEmpty();
    }
}
