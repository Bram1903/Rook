/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.step;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.collision.shape.CollisionShapes;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.block.BlockState;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

// Entity.collide steps up to any edge of a collider near the player, also with nothing under the feet there
public final class StepHeights {

    private static final double NEAR = 1.0;
    private static final double TALLEST = 1.5; // FenceBlock

    private final PacketWorld world;
    private final Predicate<MutableBox> mayTouchEntity;
    private final Map<List<Box>, double[]> heights = new IdentityHashMap<>();
    private final BlockRange blocks = new BlockRange();
    private final MutableBox near = MutableBox.empty();
    private double minY;
    private double maxY;

    public StepHeights(PacketWorld world, Predicate<MutableBox> mayTouchEntity) {
        this.world = world;
        this.mayTouchEntity = mayTouchEntity;
    }

    public boolean mayHave(double minY, double maxY, MutableBox moved) {
        this.minY = minY - SentPosition.THRESHOLD;
        this.maxY = maxY + SentPosition.THRESHOLD;
        near.set(
                moved.minX() - NEAR,
                this.minY - TALLEST,
                moved.minZ() - NEAR,
                moved.maxX() + NEAR,
                this.maxY,
                moved.maxZ() + NEAR);
        if (BlockArea.tooLarge(near)) {
            return false;
        }
        boolean predicted = world.predictions().any();
        blocks.set(near);
        while (blocks.next()) {
            if (mayHaveEdge(blocks.x(), blocks.y(), blocks.z(), predicted)) {
                return true;
            }
        }
        return mayTouchEntity.test(near);
    }

    private boolean mayHaveEdge(int x, int y, int z, boolean predicted) {
        return world.block(x, y, z).matches(StepHeights::hasEdge, this).canBeTrue()
                || predicted
                        && world.serverBlock(x, y, z)
                                .matches(StepHeights::hasEdge, this)
                                .canBeTrue();
    }

    private boolean hasEdge(BlockState state) {
        if (state.isAir()) {
            return false;
        }
        int y = blocks.y();
        for (double height : heights.computeIfAbsent(CollisionShapes.boxes(state), ColliderHeights::of)) {
            if (y + height >= minY && y + height <= maxY) {
                return true;
            }
        }
        return false;
    }
}
