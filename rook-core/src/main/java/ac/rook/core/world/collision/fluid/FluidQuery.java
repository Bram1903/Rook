/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.core.world.collision.fluid.bubble.BubbleColumns;
import ac.rook.core.world.collision.fluid.flow.FluidContact;
import ac.rook.core.world.collision.fluid.flow.FluidFlow;
import ac.rook.core.world.collision.inside.InsideQuery;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.level.material.Fluid;
import ac.rook.protocol.world.level.material.FluidState;

import java.util.List;

public final class FluidQuery {

    private static final double INSIDE = 0.001; // Entity.updateFluidHeightAndDoFluidPushing, deflate(0.001)
    private static final double ABOVE_FEET = 0.9; // Player.travel, getY() + 1.0 - 0.1
    private static final double MIN_DRIFT = 0.1; // a push of the keys that the last move did not have

    private static final AxisAlignedBox NOWHERE = MutableBox.empty();

    private final PacketWorld world;
    private final FluidFlow flow;
    private final FluidCells cells;
    private final LoadedChunks loadedChunks;
    private final BlockRange blocks = new BlockRange();
    private final MutableBox mayStartIn = MutableBox.empty();
    private final MutableBox inside = MutableBox.empty();
    private final MutableBox touched = MutableBox.empty();
    private final MutableBox certainBox = MutableBox.empty();
    private final boolean measuredAfterMove;
    private final boolean measuresFromFeet; // EntityFluidInteraction.update, which only meets the deflated box
    private final boolean countsVisitedFluids; // EntityFluidInteraction.visitedFluidDuringMovement
    private double bottom;
    private double feet;
    private boolean certain;
    private double maxBottom;
    private double maxFeet;

    public FluidQuery(PacketWorld world, Protocol protocol) {
        this.world = world;
        this.measuredAfterMove = Fluids.allMeasuredAfterMove(protocol);
        this.measuresFromFeet = protocol.isAtLeast(Release.V26_1);
        this.countsVisitedFluids = protocol.isAtLeast(Release.V26_4);
        this.flow = new FluidFlow(world, protocol);
        this.cells = new FluidCells(world);
        this.loadedChunks = new LoadedChunks(world, protocol);
    }

    public void collect(MovedBox box, BlockCollision into) {
        MutableBox start = box.last();
        MutableBox bounds = box.bounds().minmax(box.includePutBack(mayStartIn.set(start)));
        mayStartIn.set(
                mayStartIn.minX(),
                mayStartIn.minY(),
                mayStartIn.minZ(),
                mayStartIn.maxX(),
                mayStartIn.maxY() - box.aboveHead(),
                mayStartIn.maxZ());
        into.nextFluids();
        into.fluidAbove(TriState.FALSE);
        into.lavaAtFeet(TriState.FALSE);
        into.waterAtFeet(TriState.FALSE);
        into.lavaAtTickEnd(TriState.FALSE);
        into.bubbleColumns().clear();
        into.fluidRows().clear();
        if (!mayTouchFluid(bounds)) {
            return;
        }
        TriState loaded = loadedChunks.find(start);
        touch(mayStartIn, box.smallestLast(), loaded, into.fluids());
        if (into.water().touches().canBeFalse()) {
            touch(box.now(), box.smallestNow(), loadedChunks.find(box.now()), into.fluidsAfter());
        }
        if (loaded.isTrue()) {
            findRows(box, into.fluidRows());
        }
        into.lavaAtTickEnd(lavaAtTickEnd(into));
        double x = start.centerX();
        double z = start.centerZ();
        into.fluidAbove(unlessPutBack(box, cells.fluidAt(x, start.minY() + ABOVE_FEET, z)));
        into.lavaAtFeet(unlessPutBack(box, cells.lavaAt(x, start.minY(), z)));
        into.waterAtFeet(unlessPutBack(box, cells.waterAt(x, start.minY(), z)));
        certainBox.set(box.smallestNow()).deflate(InsideQuery.INSIDE_BLOCK + SentPosition.THRESHOLD);
        cells.findBubbleColumns(inside.set(bounds).deflate(InsideQuery.INSIDE_BLOCK), certainBox, into.bubbleColumns());
    }

    // ClientLevel.syncBlockState moves the player ahead of the tick that looks at its feet
    private static TriState unlessPutBack(MovedBox box, TriState found) {
        return box.mayStartElsewhere() ? TriState.UNKNOWN : found;
    }

    // Strider.checkFallDamage looks at the fluids again, behind a move that did not start in one
    private TriState lavaAtTickEnd(BlockCollision collision) {
        TriState before = collision.lava().touches();
        if (!measuredAfterMove) {
            return before;
        }
        TriState after = collision.fluidsAfter().lava().touches();
        return before.or(after.and(collision.water().touches().not()));
    }

    public void findBubbleColumns(MutableBox box, BubbleColumns into) {
        into.clear();
        inside.set(box).deflate(InsideQuery.INSIDE_BLOCK);
        cells.findBubbleColumns(inside, certainBox.set(NOWHERE), into);
    }

    public void findReentry(MovedBox box, BlockCollision into) {
        if (into.water().touches().isTrue()) {
            touch(box.now(), box.smallestNow(), into.fluidsAfter());
        }
    }

    public void findHopFluids(MovedBox box, double hop, BlockCollision into) {
        MutableBox low = box.last();
        MutableBox small = box.smallestLast();
        mayStartIn.set(low.minX(), low.minY(), low.minZ(), low.maxX(), low.maxY() + hop, low.maxZ());
        touched.set(small.minX(), small.minY() + hop, small.minZ(), small.maxX(), small.maxY(), small.maxZ());
        touch(mayStartIn, touched, into.fluidsOnHop());
    }

    // before 26.4 only the feet meet it, ClipContext.Fluid.WATER in Entity.move
    public TriState visitedWater(MovedBox box, MutableBox feet) {
        MutableBox way = countsVisitedFluids ? box.bounds() : feet;
        if (!mayTouchFluid(way)) {
            return TriState.FALSE;
        }
        if (BlockArea.tooLarge(way)) {
            return TriState.UNKNOWN;
        }
        TriState found = TriState.FALSE;
        blocks.set(way);
        while (blocks.next() && !found.isTrue()) {
            found = found.or(
                    world.block(blocks.x(), blocks.y(), blocks.z()).matches(FluidQuery::hasFluid, Fluid.WATER));
        }
        return found;
    }

    public TriState stableLavaWithin(MutableBox box, double reach) {
        return cells.stableLavaWithin(box, reach);
    }

    private void findRows(MovedBox box, FluidRows into) {
        MutableBox now = box.smallestNow();
        MutableBox last = box.smallestLast();
        double driftX = Math.max(MIN_DRIFT, Math.abs(now.minX() - last.minX())) + SentPosition.THRESHOLD;
        double driftZ = Math.max(MIN_DRIFT, Math.abs(now.minZ() - last.minZ())) + SentPosition.THRESHOLD;
        if (2.0 * driftX >= now.maxX() - now.minX() || 2.0 * driftZ >= now.maxZ() - now.minZ()) {
            return;
        }
        certainBox.set(now).deflate(driftX, 0.0, driftZ);
        int minY = BlockPosition.floor(last.minY());
        into.start(minY, now.maxY() - now.minY());
        for (int row = 0; row < FluidRows.COUNT; row++) {
            if (certainlyFluid(minY + row)) {
                into.add(row);
            }
        }
    }

    private boolean certainlyFluid(int y) {
        for (int x = BlockPosition.floor(certainBox.minX()); x < BlockPosition.ceil(certainBox.maxX()); x++) {
            for (int z = BlockPosition.floor(certainBox.minZ()); z < BlockPosition.ceil(certainBox.maxZ()); z++) {
                if (world.block(x, y, z).matches(FluidQuery::hasFluid).isTrue()) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean mayTouchFluid(MutableBox bounds) {
        return world.query()
                .box(bounds.minX(), bounds.minY(), bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ())
                .expand(SentPosition.THRESHOLD)
                .containsAnyFluid()
                .result()
                .canBeTrue();
    }

    public void collect(MutableBox box, MutableBox smallest, Fluids into) {
        into.clear();
        if (!mayTouchFluid(box)) {
            return;
        }
        touch(box, smallest, loadedChunks.find(box), into);
    }

    private void touch(MutableBox box, MutableBox smallest, TriState loaded, Fluids into) {
        if (loaded.isFalse()) {
            return;
        }
        touch(box, smallest, into);
        if (loaded.isUnknown()) {
            into.mayNotTouch();
        }
    }

    private void touch(MutableBox start, MutableBox smallest, Fluids into) {
        MutableBox box = inside.set(start).deflate(INSIDE).inflate(SentPosition.THRESHOLD);
        findCertainBox(smallest, INSIDE + SentPosition.THRESHOLD);
        bottom = start.minY() + INSIDE;
        feet = measuresFromFeet ? start.minY() : bottom;
        maxBottom = smallest.minY() + INSIDE;
        maxFeet = measuresFromFeet ? smallest.minY() : maxBottom;
        if (BlockArea.tooLarge(box)) {
            double highest = BlockPosition.ceil(box.maxY()) - feet + SentPosition.THRESHOLD;
            touchUnknown(into.water(), highest);
            touchUnknown(into.lava(), highest);
            return;
        }
        blocks.set(
                box.minX(),
                box.minY(),
                box.minZ(),
                BlockPosition.ceil(box.maxX()) - 1.0,
                BlockPosition.ceil(box.maxY()) - 1.0,
                BlockPosition.ceil(box.maxZ()) - 1.0);
        while (blocks.next()) {
            int x = blocks.x();
            int y = blocks.y();
            int z = blocks.z();
            touch(x, y, z, certainlyTouched(x, y, z), into);
        }
    }

    // empty where the start is less certain than the player is wide, which a deflated box is not
    private void findCertainBox(MutableBox smallest, double margin) {
        certainBox.set(
                smallest.minX() + margin,
                smallest.minY() + margin,
                smallest.minZ() + margin,
                smallest.maxX() - margin,
                smallest.maxY() - margin,
                smallest.maxZ() - margin);
        certain = certainBox.minX() < certainBox.maxX()
                && certainBox.minY() < certainBox.maxY()
                && certainBox.minZ() < certainBox.maxZ();
    }

    private boolean certainlyTouched(int x, int y, int z) {
        MutableBox box = certainBox;
        return certain
                && x >= BlockPosition.floor(box.minX())
                && x < BlockPosition.ceil(box.maxX())
                && y >= BlockPosition.floor(box.minY())
                && y < BlockPosition.ceil(box.maxY())
                && z >= BlockPosition.floor(box.minZ())
                && z < BlockPosition.ceil(box.maxZ());
    }

    private void touch(int x, int y, int z, boolean certainlyTouched, Fluids into) {
        switch (world.block(x, y, z)) {
            case PossibleBlock.Certain(BlockState state) -> touch(state, x, y, z, certainlyTouched, into);
            case PossibleBlock.Either(BlockState first, BlockState second) -> {
                touch(first, x, y, z, false, into);
                touch(second, x, y, z, false, into);
            }
            case PossibleBlock.Unknown unknown -> touch(unknown, y + 1.0 - feet + SentPosition.THRESHOLD, into);
        }
    }

    private void touch(BlockState state, int x, int y, int z, boolean certainlyTouched, Fluids into) {
        FluidState fluid = state.fluidState();
        if (fluid.isEmpty()) {
            return;
        }
        FluidContact contact = Fluid.LAVA.equals(fluid.type()) ? into.lava() : into.water();
        TriState fullHeight = sameAbove(fluid.type(), x, y, z);
        double minTop = y + (fullHeight.isTrue() ? 1.0 : fluid.ownHeight());
        double maxTop = y + (fullHeight.canBeTrue() ? 1.0 : fluid.ownHeight());
        if (maxTop + SentPosition.THRESHOLD < bottom) {
            return;
        }
        double minHeight = minTop - maxFeet - SentPosition.THRESHOLD;
        double maxHeight = maxTop - feet + SentPosition.THRESHOLD;
        boolean certainly = certainlyTouched && minTop - SentPosition.THRESHOLD > maxBottom;
        contact.touch(minHeight, maxHeight, certainly);
        flow.of(fluid, x, y, z);
        contact.addFlow(flow, minHeight, certainly);
    }

    private static void touch(PossibleBlock.Unknown unknown, double maxHeight, Fluids into) {
        List<BlockSummary> oneOf = unknown.oneOf();
        boolean lava = oneOf == null;
        boolean water = oneOf == null;
        for (int index = 0; oneOf != null && index < oneOf.size(); index++) {
            boolean isLava = oneOf.get(index).type().equals(BlockType.LAVA);
            lava |= isLava;
            water |= !isLava && oneOf.get(index).mayBe(BlockKind.FLUID.bit());
        }
        if (water) {
            touchUnknown(into.water(), maxHeight);
        }
        if (lava) {
            touchUnknown(into.lava(), maxHeight);
        }
    }

    private static void touchUnknown(FluidContact contact, double maxHeight) {
        contact.touch(0.0, maxHeight, false);
        contact.addAnyFlow();
    }

    private TriState sameAbove(Fluid fluid, int x, int y, int z) {
        return world.block(x, y + 1, z).matches(FluidQuery::hasFluid, fluid);
    }

    private static boolean hasFluid(BlockState state) {
        return !state.fluidState().isEmpty();
    }

    private static boolean hasFluid(Fluid fluid, BlockState state) {
        return fluid.equals(state.fluidState().type());
    }
}
