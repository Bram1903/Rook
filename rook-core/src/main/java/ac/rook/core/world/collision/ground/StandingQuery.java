/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.ground;

import ac.rook.core.math.MutableBox;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.collision.shape.CollisionShapes;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.world.block.BlockTags;
import ac.rook.protocol.world.block.BlockType;

import java.util.Set;

public final class StandingQuery {

    private static final double INSIDE = 1.0E-7; // Entity.canFallAtLeast
    private static final double LID_LIFT = 0.011; // ShulkerBoxBlockEntity.moveCollidedEntities, 0.01 over the lid

    private final PacketWorld world;
    private final CollisionShapes shapes = new CollisionShapes();
    private final MutableBox region = MutableBox.empty();

    public StandingQuery(PacketWorld world) {
        this.world = world;
    }

    public TriState fits(MutableBox standing) {
        return shapes.collidesOnServer(world, region.set(standing).deflate(INSIDE))
                .not();
    }

    public double restingBelow(MutableBox standing, double reach) {
        if (inHoldingBlock(standing) || !inLoadedChunk(standing) || onLid(standing)) {
            return standing.minY();
        }
        region.set(standing).deflate(INSIDE, 0.0, INSIDE);
        region.set(
                region.minX(), standing.minY() - reach, region.minZ(), region.maxX(), standing.minY(), region.maxZ());
        return CollisionShapes.higher(shapes.maxTopOnServer(world, region), fluidTop(region));
    }

    // a climbable block or a cobweb, in which nobody falls
    private boolean inHoldingBlock(MutableBox standing) {
        int x = BlockPosition.floor(standing.centerX());
        int y = BlockPosition.floor(standing.minY());
        int z = BlockPosition.floor(standing.centerZ());
        Set<BlockType> holding = world.data().registry(Registries.BLOCK).tag(BlockTags.FALL_DAMAGE_RESETTING);
        return world.serverBlock(x, y, z).isOneOf(holding).isTrue();
    }

    private boolean onLid(MutableBox standing) {
        region.set(standing);
        region.set(
                region.minX(),
                standing.minY() - LID_LIFT,
                region.minZ(),
                region.maxX(),
                standing.minY(),
                region.maxZ());
        return world.moving().shulkerLidMayFill(region).canBeTrue();
    }

    // LivingEntity.travelInAir, where nobody falls either
    private boolean inLoadedChunk(MutableBox standing) {
        int x = BlockPosition.floor(standing.centerX());
        int z = BlockPosition.floor(standing.centerZ());
        return world.loaded(x >> 4, z >> 4).isTrue();
    }

    private double fluidTop(MutableBox below) {
        for (int y = BlockPosition.floor(below.maxY()); y >= BlockPosition.floor(below.minY()); y--) {
            boolean fluid = world.query()
                    .box(below.minX(), y, below.minZ(), below.maxX(), y + 1.0, below.maxZ())
                    .containsAny(BlockKind.FLUID)
                    .result()
                    .canBeTrue();
            if (fluid) {
                return Math.min(y + 1.0, below.maxY());
            }
        }
        return Double.NaN;
    }
}
