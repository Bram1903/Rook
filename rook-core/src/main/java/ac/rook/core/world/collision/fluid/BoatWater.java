/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.level.material.Fluid;
import lombok.Getter;

import java.util.List;

public final class BoatWater {

    private static final double DEPTH = 0.001; // AbstractBoat.checkInWater, AbstractBoat.isUnderwater
    private static final double NO_WATER = -Double.MAX_VALUE; // AbstractBoat.checkInWater
    private static final double FULL = 1.0; // FlowingFluid.getHeight, under the same fluid

    private final PacketWorld world;
    private final BlockRange blocks = new BlockRange();
    private final Span height = new Span();
    private final Span surface = new Span();
    private final Span highest = new Span();

    @Getter
    private TriState flowsAbove = TriState.FALSE;

    public BoatWater(PacketWorld world) {
        this.world = world;
    }

    // AbstractBoat.checkInWater
    public void findLevel(MutableBox boat, Span into) {
        into.set(NO_WATER);
        setBlocks(boat, boat.minY(), Math.ceil(boat.minY() + DEPTH) - 1.0);
        while (blocks.next()) {
            findHeight(blocks.x(), blocks.y(), blocks.z());
            into.set(
                    Math.max(into.min(), surface(blocks.y(), height.min())),
                    Math.max(into.max(), surface(blocks.y(), height.max())));
        }
    }

    // whether checkInWater finds water at each height from the boat's up to the highest
    public boolean coversUpTo(double maxY, MutableBox boat, Span level) {
        double top = Math.floor(maxY);
        for (double y = Math.floor(boat.minY()); y < top; y++) {
            findHighest(boat, y);
            if (highest.min() < FULL) {
                return false;
            }
        }
        findLevel(boat.move(0.0, maxY - boat.minY(), 0.0), level);
        return maxY < level.min();
    }

    // AbstractBoat.isUnderwater
    public TriState isUnder(MutableBox boat) {
        TriState under = TriState.FALSE;
        flowsAbove = TriState.FALSE;
        double top = boat.maxY() + DEPTH;
        setBlocks(boat, boat.maxY(), Math.ceil(top) - 1.0);
        while (blocks.next()) {
            findHeight(blocks.x(), blocks.y(), blocks.z());
            surface.set(surface(blocks.y(), height.min()), surface(blocks.y(), height.max()));
            TriState below = isBelow(top, surface);
            under = under.or(below);
            flowsAbove = flowsAbove.or(below.and(flows(blocks.x(), blocks.y(), blocks.z())));
        }
        return under;
    }

    public static TriState isBelow(double y, Span level) {
        return TriState.oneOf(TriState.of(y < level.min()), TriState.of(y < level.max()));
    }

    // AbstractBoat.getWaterLevelAbove
    public void findLevelAbove(MutableBox boat, double lastMovedY, Span into) {
        double end = Math.ceil(boat.maxY() - lastMovedY);
        double y = Math.floor(boat.maxY());
        while (y < end) {
            findHighest(boat, y);
            if (highest.min() < FULL) {
                into.set(y + highest.min(), highest.max() < FULL ? y + highest.max() : end + 1.0);
                return;
            }
            y++;
        }
        into.set(end + 1.0);
    }

    private void findHighest(MutableBox boat, double y) {
        highest.set(0.0);
        setBlocks(boat, y, y);
        while (blocks.next()) {
            findHeight(blocks.x(), blocks.y(), blocks.z());
            highest.set(Math.max(highest.min(), height.min()), Math.max(highest.max(), height.max()));
        }
    }

    private static double surface(int y, double height) {
        return height > 0.0 ? (float) (y + height) : NO_WATER;
    }

    private void setBlocks(MutableBox boat, double minY, double maxY) {
        blocks.set(boat.minX(), minY, boat.minZ(), Math.ceil(boat.maxX()) - 1.0, maxY, Math.ceil(boat.maxZ()) - 1.0);
    }

    private void findHeight(int x, int y, int z) {
        TriState full = world.block(x, y + 1, z).matches(BoatWater::isWater);
        switch (world.block(x, y, z)) {
            case PossibleBlock.Certain(BlockState state) -> findHeight(state, state, full);
            case PossibleBlock.Either(BlockState first, BlockState second) -> findHeight(first, second, full);
            case PossibleBlock.Unknown unknown -> height.set(0.0, mayBeWater(unknown) ? FULL : 0.0);
        }
    }

    private void findHeight(BlockState first, BlockState second, TriState full) {
        height.set(
                Math.min(height(first, full.isTrue()), height(second, full.isTrue())),
                Math.max(height(first, full.canBeTrue()), height(second, full.canBeTrue())));
    }

    private TriState flows(int x, int y, int z) {
        return world.block(x, y, z)
                .matches(state -> isWater(state) && !state.fluidState().isSource());
    }

    private static double height(BlockState state, boolean full) {
        if (!isWater(state)) {
            return 0.0;
        }
        return full ? FULL : state.fluidState().ownHeight();
    }

    private static boolean mayBeWater(PossibleBlock.Unknown unknown) {
        List<BlockSummary> oneOf = unknown.oneOf();
        return oneOf == null
                || oneOf.stream()
                        .anyMatch(block -> !block.type().equals(BlockType.LAVA) && block.mayBe(BlockKind.FLUID.bit()));
    }

    private static boolean isWater(BlockState state) {
        return !state.fluidState().isEmpty()
                && !Fluid.LAVA.equals(state.fluidState().type());
    }
}
