/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision;

import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.change.prediction.PredictedBreaks;
import ac.rook.core.world.collision.climb.ClimbableQuery;
import ac.rook.core.world.collision.fluid.FluidQuery;
import ac.rook.core.world.collision.fluid.Fluids;
import ac.rook.core.world.collision.fluid.bubble.BubbleColumns;
import ac.rook.core.world.collision.inside.InsideBlocks;
import ac.rook.core.world.collision.inside.InsideQuery;
import ac.rook.core.world.collision.inside.Suffocation;
import ac.rook.core.world.collision.push.GeyserQuery;
import ac.rook.core.world.collision.push.PutBackQuery;
import ac.rook.core.world.collision.shape.ColliderQuery;
import ac.rook.core.world.collision.shape.PoseFits;
import ac.rook.core.world.collision.shape.RiseQuery;
import ac.rook.core.world.collision.step.StepHeights;
import ac.rook.core.world.collision.support.BlocksBelow;
import ac.rook.core.world.collision.support.SupportQuery;
import ac.rook.core.world.collision.support.SupportedMove;
import ac.rook.core.world.collision.support.SupportingBlocks;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;

import java.util.List;
import java.util.function.Predicate;

public final class BlockCollisionQuery {

    private static final Predicate<BlockState> LAVA = state -> BlockType.LAVA.equals(state.type());
    private static final List<Direction> HORIZONTAL =
            List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);

    private static final double SAME_WIDTH = 1.0E-6; // two boxes that differ by rounding alone

    private final PacketWorld world;
    private final ColliderQuery colliders;
    private final BlockFactors factors;
    private final SupportingBlocks noSupport = new SupportingBlocks();
    private final ClimbableQuery climbables;
    private final FluidQuery fluids;
    private final InsideQuery inside;
    private final Suffocation suffocation;
    private final GeyserQuery geysers;
    private final PutBackQuery putBack;
    private final SupportQuery supports;
    private final BlocksBelow below;
    private final MutableBox putBackTo = MutableBox.empty();
    private final MutableBox beside = MutableBox.empty();
    private final PredictedBreaks.ServerShapes serverShapes;

    public BlockCollisionQuery(PacketWorld world, Protocol protocol) {
        this.world = world;
        this.colliders = new ColliderQuery(world);
        this.factors = new BlockFactors(protocol);
        noSupport.inAir();
        this.climbables = new ClimbableQuery(world, protocol);
        this.fluids = new FluidQuery(world, protocol);
        this.inside = new InsideQuery(world);
        this.suffocation = new Suffocation(world, protocol);
        this.geysers = new GeyserQuery(world);
        this.putBack = new PutBackQuery(world);
        this.supports = new SupportQuery(world);
        this.below = new BlocksBelow(world);
        this.serverShapes = colliders::collidesOnServer;
    }

    // ClientLevel.onChunkLoaded, unload, tickEntities
    public TriState ticksAt(double x, double z) {
        return world.loaded(BlockPosition.floor(x) >> 4, BlockPosition.floor(z) >> 4);
    }

    public void cache(MovedBox box) {
        colliders.cache(box);
    }

    public void findPutBack(MovedBox box, BlockCollision into) {
        putBack.collect(box.last(), box.smallestLast(), into.putBack());
    }

    public void clearCache() {
        colliders.clearCache();
    }

    public void findPoses(MutableBox standing, MutableBox crouching, MutableBox swimming, PoseFits into) {
        colliders.findPoses(standing, crouching, swimming, into);
    }

    public TriState fits(MutableBox posed) {
        return colliders.fits(posed);
    }

    public void findSuffocation(
            MovedBox box, MutableBox posed, double width, boolean ownPlacements, BlockCollision into) {
        MutableBox largest = box.includePutBack(posed);
        if (!suffocation.mayTouchSolid(largest)) {
            into.pushOutSides().clear();
        } else if (cornersKnown(largest, box.smallestLast(), width)) {
            suffocation.findClosestSides(largest, box.smallestLast(), ownPlacements, into.pushOutSides());
        } else {
            suffocation.findSides(largest, width, ownPlacements, into.pushOutSides());
        }
    }

    private boolean cornersKnown(MutableBox largest, MutableBox smallest, double width) {
        return smallest.maxX() - smallest.minX() > width - SAME_WIDTH
                && smallest.maxZ() - smallest.minZ() > width - SAME_WIDTH
                && world.moving()
                        .pistonNear(beside.set(largest).inflate(1.0, 0.0, 1.0))
                        .isFalse();
    }

    public void collect(MovedBox box, SupportedMove move, BlockCollision into) {
        world.predictions().breaks().moved(box.smallestLast(), box.smallestNow(), serverShapes);
        world.predictions().placements().moved(box.smallestNow());
        climbables.collect(box.last(), box.now(), into);
        colliders.findSides(box, into);
        into.hopCeiling(TriState.FALSE);
        into.lowerCeilingAhead(false);
        into.clearRiseStops();
        into.ceilingSearch(0.0);
        into.steppedUp(TriState.FALSE);
        into.landedBeforeStep(TriState.FALSE);
        into.clearEdges();
        fluids.collect(box, into);
        inside.collect(box, into);
        boolean inPowderSnow = into.inside()
                .powderSnow()
                .or(into.previousInside().powderSnow())
                .canBeTrue();
        into.climbable().powderSnow(inPowderSnow && world.powderSnow().mayWalkOn() ? TriState.UNKNOWN : TriState.FALSE);
        findPushes(box, into);
        findFactors(box, move, into);
        if (!into.putBack().isZero()) {
            findPutBackClimbable(box.last(), into);
        }
    }

    public void findReentry(MovedBox box, BlockCollision into) {
        fluids.findReentry(box, into);
    }

    public void findFluids(MovedBox box, BlockCollision into) {
        fluids.collect(box, into);
    }

    public void findFluids(MutableBox box, MutableBox smallest, Fluids into) {
        fluids.collect(box, smallest, into);
    }

    public boolean mayTouchFluid(MutableBox box) {
        return fluids.mayTouchFluid(box);
    }

    public void findInside(MutableBox box, InsideBlocks into) {
        inside.findPossible(box, into);
    }

    // LivingEntity.onClimbable, and in powder snow it may walk on
    public boolean mayClimb(MutableBox box, InsideBlocks inside) {
        boolean climbsSnow =
                inside.powderSnow().canBeTrue() && world.powderSnow().mayWalkOn();
        return climbsSnow || climbables.mayHold(box);
    }

    public void findBubbleColumns(MutableBox box, BubbleColumns into) {
        fluids.findBubbleColumns(box, into);
    }

    public void findFallReset(MovedBox box, MutableBox path, BlockCollision into) {
        inside.findFallReset(path, into.inside());
        into.inside().water(fluids.visitedWater(box, path));
    }

    public void findHopFluids(MovedBox box, double hop, BlockCollision into) {
        fluids.findHopFluids(box, hop, into);
    }

    public void findHopCeiling(MovedBox box, double hop, BlockCollision into) {
        colliders.findHopCeiling(box, hop, into);
    }

    public void findLowerCeiling(MovedBox box, double rise, BlockCollision into) {
        colliders.findLowerCeiling(box, rise, into);
    }

    public RiseQuery rises(Predicate<MutableBox> mayTouchEntity) {
        return new RiseQuery(colliders, mayTouchEntity);
    }

    public boolean entered(MovedBox box) {
        return colliders.entered(box);
    }

    public void findStepUp(MovedBox box, BlockCollision into) {
        colliders.findStepUp(box, into);
    }

    public StepHeights stepHeights(Predicate<MutableBox> mayTouchEntity) {
        return new StepHeights(world, mayTouchEntity);
    }

    public void findLanding(MovedBox box, double fall, BlockCollision into) {
        into.landedBeforeStep(groundWithin(box.last(), fall));
    }

    // LiquidBlock.STABLE_SHAPE is a wall to a strider that sinks beside it
    public void findLavaSides(MovedBox box, BlockCollision into) {
        double feet = box.last().minY();
        double fall = feet - box.now().minY();
        if (fall <= 0.0 || BlockArea.tooLarge(box.bounds())) {
            return;
        }
        for (Direction side : HORIZONTAL) {
            box.adjacent(side, beside);
            beside.set(beside.minX(), feet, beside.minZ(), beside.maxX(), feet, beside.maxZ());
            TriState lava = fluids.stableLavaWithin(beside, fall).and(TriState.UNKNOWN);
            into.collides(side, into.collides(side).or(lava));
        }
    }

    public void findLavaLanding(MovedBox box, double fall, BlockCollision into) {
        into.landedBeforeStep(into.landedBeforeStep().or(fluids.stableLavaWithin(box.last(), fall)));
    }

    public void findEdges(MovedBox box, Span stepHeight, double push, boolean onGround, BlockCollision into) {
        colliders.findEdges(box, stepHeight, push, onGround, into);
    }

    public TriState groundWithin(MutableBox box, double reach) {
        return colliders.groundWithin(box, reach);
    }

    public TriState boatGround(MutableBox boat, Span friction) {
        return colliders.boatGround(boat, friction);
    }

    private void findFactors(MovedBox box, SupportedMove move, BlockCollision into) {
        updateFactors(move.supportBefore(), move.from());
        into.ground().beforeMove(factors);
        if (move.mayStandOnLava()) {
            into.ground().onLavaBefore(below.matches(move.supportBefore(), move.from(), BlockFactors.LANDED_ON, LAVA));
        }
        supports.findArea(move, box);
        boolean mayMatter =
                move.mayStandOnLava() || factors.mayApply(world, move.support().area(), move.to());
        if (into.pushed().isZero() && mayMatter) {
            supports.find(move, box);
        }
        updateFactors(move.support(), move.to());
        into.ground().afterMove(factors);
    }

    // Entity.getBlockSpeedFactor of an entity that no block supports
    public void includeSpeedInAir(MutableBox at, Span into) {
        factors.update(below, noSupport, at);
        into.include(factors.speedFactor());
    }

    private void updateFactors(SupportingBlocks support, MutableBox at) {
        if (support.found() || factors.mayApply(world, support.area(), at)) {
            factors.update(below, support, at);
        } else {
            factors.clear();
        }
    }

    // LivingEntity.onClimbable, at the feet where the player was put back
    private void findPutBackClimbable(MutableBox last, BlockCollision into) {
        Displacement putBack = into.putBack();
        double x = last.centerX();
        double z = last.centerZ();
        putBackTo.set(
                x + putBack.x().min(),
                last.minY() + putBack.y().min(),
                z + putBack.z().min(),
                x + putBack.x().max(),
                last.minY() + putBack.y().max(),
                z + putBack.z().max());
        if (into.climbable().before().canBeTrue() || climbables.mayHold(putBackTo)) {
            into.climbable().before(TriState.UNKNOWN);
        }
    }

    public void findPushes(MutableBox box, Displacement into) {
        world.moving().pushOn(box, into);
    }

    public boolean slimeMayPush(MutableBox box) {
        return world.moving().slimeMayPush(box);
    }

    private void findPushes(MovedBox box, BlockCollision into) {
        MutableBox bounds = box.bounds();
        findPushes(bounds, into.pushed());
        into.pushedBySlime(slimeMayPush(bounds));
        into.geysers(geysers.count(box.now()));
    }
}
