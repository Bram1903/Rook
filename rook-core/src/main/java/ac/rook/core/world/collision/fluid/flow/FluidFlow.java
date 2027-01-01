/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid.flow;

import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.collision.shape.CollisionShapes;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.level.material.FluidState;
import lombok.Getter;

import java.util.Set;

// FlowingFluid.getFlow
@Getter
public final class FluidFlow {

    private static final float FULL_HEIGHT = 0.8888889F; // FlowingFluid.getFlow
    private static final double MIN_LENGTH = 1.0E-5F; // Vec3.normalize
    private static final double MIN_FALLING_SHARE = 1.0 / Math.sqrt(1.0 + 6.0 * 6.0); // FlowingFluid.getFlow, 6 down
    // full to a collision, but BlockState.isFaceSturdy goes by a smaller shape
    private static final Set<BlockType> NOT_STURDY =
            Set.of(BlockType.CHORUS_FLOWER, BlockType.MOVING_PISTON, BlockType.POWDER_SNOW, BlockType.SCAFFOLDING);
    private static final double MAX_DROP = 2.0; // over twice the height of a full fluid

    private final PacketWorld world;
    private final FlowBlockers blockers;
    private final Span x = new Span();
    private final Span y = new Span();
    private final Span z = new Span();
    private final Span drop = new Span();
    private final Span slopeX = new Span();
    private final Span slopeZ = new Span();

    public FluidFlow(PacketWorld world, Protocol protocol) {
        this.world = world;
        this.blockers = new FlowBlockers(world, protocol);
    }

    public void of(FluidState fluid, int blockX, int blockY, int blockZ) {
        slopeX.set(0.0);
        slopeZ.set(0.0);
        dropTo(fluid, blockX, blockY, blockZ - 1);
        slopeZ.add(-drop.max(), -drop.min());
        dropTo(fluid, blockX + 1, blockY, blockZ);
        slopeX.add(drop.min(), drop.max());
        dropTo(fluid, blockX, blockY, blockZ + 1);
        slopeZ.add(drop.min(), drop.max());
        dropTo(fluid, blockX - 1, blockY, blockZ);
        slopeX.add(-drop.max(), -drop.min());
        normalize(slopeX, slopeZ, x);
        normalize(slopeZ, slopeX, z);
        y.set(0.0);
        if (fluid.isFalling()) {
            TriState wall = besideWall(fluid, blockX, blockY, blockZ);
            double min = wall.canBeTrue() ? MIN_FALLING_SHARE : 1.0;
            double max = wall.isTrue() ? MIN_FALLING_SHARE : 1.0;
            x.multiply(min, max);
            z.multiply(min, max);
            y.set(wall.canBeTrue() ? -1.0 : 0.0, wall.isTrue() ? -6.0 * MIN_FALLING_SHARE : 0.0);
        }
    }

    // FlowingFluid.getFlow, a solid face beside it or above that pulls the flow down
    private TriState besideWall(FluidState fluid, int x, int y, int z) {
        return isWall(fluid, x, y, z - 1)
                .or(isWall(fluid, x, y, z + 1))
                .or(isWall(fluid, x - 1, y, z))
                .or(isWall(fluid, x + 1, y, z));
    }

    private TriState isWall(FluidState fluid, int x, int y, int z) {
        return isWall(fluid, world.block(x, y, z)).or(isWall(fluid, world.block(x, y + 1, z)));
    }

    private static TriState isWall(FluidState fluid, PossibleBlock block) {
        TriState solid = block.matches(FluidFlow::isSolid, fluid);
        return solid.isFalse() ? block.matches(FluidFlow::isOpen, fluid).not().and(TriState.UNKNOWN) : solid;
    }

    private static boolean isOpen(FluidState fluid, BlockState state) {
        return same(fluid, state.fluidState())
                || !NOT_STURDY.contains(state.type())
                        && CollisionShapes.boxes(state).isEmpty();
    }

    // FlowingFluid.isSolidFace, not for ice, a block with the fluid in it and the blocks that support nothing
    private static boolean isSolid(FluidState fluid, BlockState state) {
        String path = state.type().identifier().path();
        return !same(fluid, state.fluidState())
                && !NOT_STURDY.contains(state.type())
                && CollisionShapes.boxes(state).equals(Shape.FULL_BLOCK.boxes())
                && !path.endsWith("ice")
                && !path.endsWith("_leaves")
                && !path.endsWith("shulker_box");
    }

    private void dropTo(FluidState fluid, int x, int y, int z) {
        drop.clear();
        switch (world.block(x, y, z)) {
            case PossibleBlock.Certain(BlockState side) -> dropTo(fluid, side, x, y, z);
            case PossibleBlock.Either(BlockState first, BlockState second) -> {
                dropTo(fluid, first, x, y, z);
                dropTo(fluid, second, x, y, z);
            }
            case PossibleBlock.Unknown _ -> drop.set(-1.0, MAX_DROP);
        }
    }

    private void dropTo(FluidState fluid, BlockState side, int x, int y, int z) {
        FluidState adjacent = side.fluidState();
        if (!adjacent.isEmpty()) {
            drop.include(same(fluid, adjacent) ? fluid.ownHeight() - adjacent.ownHeight() : 0.0);
        } else if (blockers.blocks(side)) {
            drop.include(0.0);
        } else {
            dropBelow(fluid, x, y - 1, z);
        }
    }

    private void dropBelow(FluidState fluid, int x, int y, int z) {
        switch (world.block(x, y, z)) {
            case PossibleBlock.Certain(BlockState below) -> dropBelow(fluid, below);
            case PossibleBlock.Either(BlockState first, BlockState second) -> {
                dropBelow(fluid, first);
                dropBelow(fluid, second);
            }
            case PossibleBlock.Unknown _ -> drop.include(0.0).include(MAX_DROP);
        }
    }

    private void dropBelow(FluidState fluid, BlockState below) {
        FluidState lower = below.fluidState();
        drop.include(same(fluid, lower) ? fluid.ownHeight() - (lower.ownHeight() - FULL_HEIGHT) : 0.0);
    }

    private static boolean same(FluidState fluid, FluidState other) {
        return fluid.type().equals(other.type());
    }

    // Vec3.normalize
    private static void normalize(Span along, Span other, Span into) {
        double min = other.contains(0.0) ? 0.0 : Math.min(Math.abs(other.min()), Math.abs(other.max()));
        double max = Math.max(Math.abs(other.min()), Math.abs(other.max()));
        into.set(share(along.min(), along.min() < 0.0 ? min : max), share(along.max(), along.max() > 0.0 ? min : max));
    }

    static double share(double along, double other) {
        double length = Math.sqrt(along * along + other * other);
        return length < MIN_LENGTH ? 0.0 : along / length;
    }
}
