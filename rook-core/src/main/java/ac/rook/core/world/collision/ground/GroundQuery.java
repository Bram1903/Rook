/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.ground;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.collision.shape.CollisionShapes;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.level.material.Fluid;

import java.util.function.Predicate;

public final class GroundQuery {

    private static final double INSIDE = 1.0E-7; // Entity.canFallAtLeast

    private final PacketWorld world;
    private final CollisionShapes shapes = new CollisionShapes();
    private final MutableBox underStart = MutableBox.empty();
    private final MutableBox underEnd = MutableBox.empty();
    private final MutableBox underCorner = MutableBox.empty();
    private final MutableBox feet = MutableBox.empty();
    private final MutableBox landing = MutableBox.empty();
    private final MutableBox way = MutableBox.empty();
    private final Displacement pushed = new Displacement();
    private final BlockRange blocks = new BlockRange();
    private final Blocks predicted;
    private final Blocks sent;

    public GroundQuery(PacketWorld world) {
        this.world = world;
        this.predicted = box -> shapes.supports(world, box);
        this.sent = box -> shapes.supportsOnServer(world, box);
    }

    public TriState groundUnder(Footprint start, Footprint end) {
        return groundUnder(start, end, predicted);
    }

    public TriState serverGround(Footprint start, Footprint end) {
        return groundUnder(start, end, sent);
    }

    // Entity.collide lands under the start, steps up from there and keeps that height where a fast move ends behind it.
    // It moves along x, then z or the reverse, so the block it steps up on may be on either way
    public TriState steppedOver(
            Footprint start, Footprint end, double stepHeight, Predicate<MutableBox> entityCarries) {
        feet(start, end, feet);
        if (BlockArea.tooLarge(feet) || !mayLand(start, end, stepHeight, entityCarries)) {
            return TriState.FALSE;
        }
        TriState xFirst = alongPath(corner(underEnd, underStart));
        return xFirst.or(alongPath(corner(underStart, underEnd))).and(TriState.UNKNOWN);
    }

    public boolean mayLand(Footprint start, Footprint end, double stepHeight, Predicate<MutableBox> entityCarries) {
        double endY = end.box().minY();
        landing.set(start.box()).deflate(INSIDE, 0.0, INSIDE);
        landing.set(
                landing.minX(),
                endY - stepHeight - INSIDE,
                landing.minZ(),
                landing.maxX(),
                Math.min(start.box().minY(), endY),
                landing.maxZ());
        return shapes.collides(world, landing).canBeTrue() || entityCarries.test(landing);
    }

    private TriState alongPath(MutableBox corner) {
        way.set(corner).minmax(underStart);
        TriState toCorner = predicted.collides(way);
        way.set(corner).minmax(underEnd);
        return toCorner.or(predicted.collides(way));
    }

    // Entity.collectColliders
    public TriState mayCollide(MutableBox start, MutableBox path) {
        return world.border().mayBeNear(start, path)
                ? TriState.UNKNOWN
                : shapes.collides(world, path).or(movingBlockCollides(path));
    }

    public boolean mayBePushedDown(MutableBox box) {
        world.moving().pushOn(box, pushed);
        return pushed.y().min() < 0.0;
    }

    public boolean mayTouchLava(MutableBox path) {
        boolean fluid = world.query()
                .box(path.minX(), path.minY(), path.minZ(), path.maxX(), path.maxY(), path.maxZ())
                .containsAnyFluid()
                .result()
                .canBeTrue();
        if (!fluid || BlockArea.tooLarge(path)) {
            return fluid;
        }
        blocks.set(path);
        while (blocks.next()) {
            if (world.block(blocks.x(), blocks.y(), blocks.z())
                    .matches(GroundQuery::isLava)
                    .canBeTrue()) {
                return true;
            }
        }
        return false;
    }

    private static boolean isLava(BlockState state) {
        return Fluid.LAVA.equals(state.fluidState().type());
    }

    public MutableBox feet(Footprint start, Footprint end, MutableBox into) {
        double feetY = end.box().minY();
        start.under(feetY, underStart);
        end.under(feetY, underEnd);
        return into.set(underStart).minmax(underEnd);
    }

    private TriState groundUnder(Footprint start, Footprint end, Blocks blocks) {
        feet(start, end, feet);
        TriState under = blocks.collides(underStart);
        if (!under.isTrue()) {
            under = under.or(blocks.collides(underEnd));
        }
        return under.isTrue() ? under : under.or(movingBlockCollides(feet)).or(mayBeUnloaded());
    }

    private MutableBox corner(MutableBox alongX, MutableBox alongZ) {
        return underCorner.set(
                alongX.minX(), alongX.minY(), alongZ.minZ(), alongX.maxX(), alongX.maxY(), alongZ.maxZ());
    }

    private TriState mayBeUnloaded() {
        TriState chunks = world.hasChunksAt(
                BlockPosition.floor(feet.minX()),
                BlockPosition.floor(feet.minZ()),
                BlockPosition.floor(feet.maxX()),
                BlockPosition.floor(feet.maxZ()));
        return chunks.isTrue() ? TriState.FALSE : TriState.UNKNOWN;
    }

    private TriState movingBlockCollides(MutableBox box) {
        return world.moving().pistonNear(box).or(world.moving().shulkerLidMayFill(box));
    }

    @FunctionalInterface
    private interface Blocks {

        TriState collides(MutableBox box);
    }
}
