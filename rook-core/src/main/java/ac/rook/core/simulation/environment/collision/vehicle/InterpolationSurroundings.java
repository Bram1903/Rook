/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision.vehicle;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Area;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.replica.vehicle.mount.state.NautilusState;
import ac.rook.core.simulation.environment.vehicle.VehicleSize;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.tick.vehicle.RemountInterpolation;
import ac.rook.core.simulation.tick.vehicle.UncontrolledMount;
import ac.rook.core.simulation.vehicle.ridden.FloatStrider;
import ac.rook.core.simulation.vehicle.ridden.RiddenTravel;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.core.world.collision.fluid.Fluids;
import ac.rook.core.world.collision.fluid.flow.FluidContact;
import ac.rook.core.world.collision.inside.InsideBlocks;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;

import java.util.function.Predicate;

// what a mount meets where it is itself, which its rider does not send while it interpolates
final class InterpolationSurroundings {

    private static final int NONE = Integer.MIN_VALUE;
    private static final Direction[] HORIZONTAL = {Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};
    private static final double NEAR = 1.0; // more than a mount moves on its way

    private final BlockCollisionQuery collisionQuery;
    private final Predicate<AxisAlignedBox> mayCollide;
    private final ClientTicks ticks;
    private final InterpolationTarget interpolationTarget;
    private final MovedBox box;
    private final boolean pushedOnEntry;
    private final boolean interpolatesFirst; // Entity.commonTick, LivingEntity.aiStep before
    private final boolean keepsNoMotion; // LivingEntity.lerpTo has the interpolation where it was sent to
    private final Area still = new Area().set(0.0, 0.0, 0.0);
    private final Area moved = new Area();
    private final PossiblePosition interpolated = new PossiblePosition();
    private final PossiblePosition placeBefore = new PossiblePosition();
    private final MountBoxes boxes = new MountBoxes();
    private final MutableBox target = MutableBox.empty();
    private final InsideBlocks fallInside = new InsideBlocks();
    private int placedId = NONE;
    private long placedAt;
    private long uncontrolledAt;

    InterpolationSurroundings(
            BlockCollisionQuery collisionQuery,
            Predicate<AxisAlignedBox> mayCollide,
            MovedBox box,
            ClientTicks ticks,
            Protocol protocol) {
        this.collisionQuery = collisionQuery;
        this.mayCollide = mayCollide;
        this.box = box;
        this.ticks = ticks;
        this.interpolationTarget = new InterpolationTarget(collisionQuery);
        this.pushedOnEntry = Fluids.waterMeasuredAfterMove(protocol);
        this.interpolatesFirst = protocol.isAtLeast(Release.V26_3);
        this.keepsNoMotion = !protocol.isAtLeast(Release.V1_21_5);
    }

    void placed(TrackedEntity mount, Location place) {
        placeBefore.set(place.x(), place.y(), place.z());
        placed(mount);
    }

    private void placed(TrackedEntity mount, PossiblePosition place) {
        placeBefore.set(place);
        placed(mount);
    }

    private void placed(TrackedEntity mount) {
        placedAt = ticks.count();
        placedId = mount.id();
    }

    void collect(Tick tick, TrackedEntity vehicle, VehicleSize size, BlockCollision collision) {
        tick.vehicle().interpolation().mayStepUp(true);
        if (tick.vehicle().mayInterpolate()) {
            collectBlocks(tick, vehicle, size);
        } else if (tick.vehicle().mounting()
                && vehicle.position().ridden().driven().mount().mayInterpolate(ticks.count())) {
            findBoxes(vehicle, still, size);
            findFluids(collision);
            findStep(tick);
        }
        tick.vehicle().mount().certainlyFalls(tick.vehicle().mounting() && fallsFreely(tick, vehicle, size));
        if (tick.vehicle().mount().certainlyFalls() && !tick.vehicle().mount().atRest() && mayStay(tick, size)) {
            tick.vehicle().mount().highestMove(Double.POSITIVE_INFINITY);
        }
    }

    void applyUncontrolled(Tick tick, TrackedEntity mount, VehicleSize size) {
        UncontrolledMount uncontrolled = tick.vehicle().uncontrolledMount();
        PossiblePosition at = mount.position().ridden().at(ticks.count());
        // Entity.baseTick looks for fluids
        boolean uncontrolledBefore = uncontrolledAt == ticks.count() - 1;
        PossiblePosition from = seeksFluidsFirst(mount) ? placeBefore : at;
        boxes.set(from, still, size);
        collisionQuery.findFluids(boxes.passed(), boxes.smallest(), uncontrolled.fluids());
        FluidContact lava = uncontrolled.fluids().lava();
        uncontrolled.pushedByFluids(!NautilusState.TYPES.contains(mount.type()));
        uncontrolled.undragged(mount.position().ridden().undragged(ticks.count()));
        uncontrolled.mayBeStopped(mount.riding().mayBeUncontrolled());
        uncontrolled.mayEnterWater(pushedOnEntry
                && !uncontrolledBefore
                && tick.collision().water().touches().canBeFalse());
        if (EntityType.STRIDER.equals(mount.type()) && lava.touches().canBeTrue()) {
            TriState floats =
                    FloatStrider.floatsAt(at.minY(), from.minY() + lava.height().max());
            TriState floatsHigher =
                    FloatStrider.floatsAt(at.maxY(), from.maxY() + lava.height().max());
            uncontrolled.floats(lava.touches().and(TriState.oneOf(floats, floatsHigher)));
        }
        placed(mount, at);
        uncontrolledAt = ticks.count();
    }

    // ServerboundMoveVehiclePacket.fromEntity sends the target, and what stops or pushes the mount is where it stands
    private void collectBlocks(Tick tick, TrackedEntity mount, VehicleSize size) {
        Area lastMotion = tick.vehicle().lastMotion();
        moved.set(lastMotion).include(still);
        if (keepsNoMotion) {
            lastMotion.set(still);
        }
        findBoxes(mount, moved, size);
        BlockCollision collision = tick.collision();
        RemountInterpolation remount = tick.vehicle().interpolation().remount();
        boolean interpolates = remount == RemountInterpolation.STARTS || remount == RemountInterpolation.GOES_ON;
        boolean ended = remount == RemountInterpolation.ENDED_UNCONTROLLED
                && !interpolated.sameAs(
                        mount.position().ridden().driven().mount().from());
        if (tick.vehicle().interpolation().sentTicks() > 1) { // it ticks once more on its way to where it was sent
            boxes.passed().minmax(box.now());
            boxes.smallest().intersect(box.smallestNow());
        }
        if (interpolates || ended) {
            findFluids(collision);
        }
        if (interpolates
                && mayBeStopped(
                        target.set(boxes.passed()).expandTowards(0.0, moved.y().max(), 0.0))) {
            collision.collides(Direction.UP, collision.collides(Direction.UP).or(TriState.UNKNOWN));
        }
        if (interpolates && mayBeStopped(boxes.passed().inflate(NEAR, 0.0, NEAR))) {
            mayHitWall(collision);
        }
        findStep(tick);
        tick.vehicle().interpolation().mayStop(interpolates && mayStay(tick, size));
        tick.vehicle().interpolation().ended(tick.vehicle().interpolation().ended() && certainlyFalls(tick));
    }

    private void findStep(Tick tick) {
        double reach = tick.attributes().movementSpeed().max() * RiddenTravel.GROUND_TICKS;
        tick.vehicle().interpolation().mayStepUp(mayBeStopped(boxes.passed().inflate(reach, 0.0, reach)));
    }

    private boolean fallsFreely(Tick tick, TrackedEntity mount, VehicleSize size) {
        PossiblePosition within = mount.position().ridden().driven().mount().within();
        boxes.set(within, still, size);
        MutableBox bounds = boxes.passed().minmax(box.bounds());
        if (tick.previous().onGround() || mayCollide.test(bounds) || collisionQuery.mayTouchFluid(bounds)) {
            return false;
        }
        double highest = Math.max(
                within.maxY(), Math.max(tick.previous().y(), tick.current().y()));
        double reach = highest - bounds.minY() + tick.attributes().stepHeight().max();
        target.set(bounds.minX(), highest, bounds.minZ(), bounds.maxX(), bounds.maxY(), bounds.maxZ());
        if (!collisionQuery.groundWithin(target, reach).isFalse()) {
            return false;
        }
        collisionQuery.findInside(bounds, fallInside);
        TriState slowed = fallInside.stuck().or(fallInside.stuckNonLiving()).or(fallInside.honey());
        return slowed.isFalse() && !collisionQuery.mayClimb(bounds, fallInside);
    }

    // a jump or a swim on the way does not show in what was sent, and ends unseen on the ground
    private boolean certainlyFalls(Tick tick) {
        MutableBox bounds = box.bounds();
        double stepHeight = tick.attributes().stepHeight().max();
        return collisionQuery.groundWithin(bounds, stepHeight).isFalse() && !collisionQuery.mayTouchFluid(bounds);
    }

    private boolean mayStay(Tick tick, VehicleSize size) {
        Area motion = tick.vehicle().lastMotion();
        if (!mayBeStopped(target.set(box.last()).expand(motion))) {
            return false;
        }
        boxes.set(interpolated, still, size);
        double stepHeight = tick.attributes().stepHeight().max();
        return mayBeStopped(target.set(box.last())
                .expand(interpolationTarget.moved(boxes.smallest(), box.last(), motion, stepHeight)));
    }

    private void findBoxes(TrackedEntity mount, Area motion, VehicleSize size) {
        interpolated.set(mount.position().ridden().driven().mount().within());
        if (seeksFluidsFirst(mount)) {
            interpolated.include(placeBefore);
        }
        boxes.set(interpolated, motion, size);
        boxes.smallest().intersect(box.smallestLast());
        boxes.passed().minmax(box.last());
    }

    private void findFluids(BlockCollision collision) {
        collisionQuery.findFluids(boxes.passed(), boxes.smallest(), collision.fluids());
        // LivingEntity.checkFallDamage, where the mount itself falls in
        target.set(boxes.passed()).minmax(box.now());
        collisionQuery.findFluids(target, boxes.smallest().intersect(box.smallestNow()), collision.fluidsAfter());
        collision.fluidRows().clear();
        if (collision.lava().touches().canBeTrue()) {
            collision.lavaAtTickEnd(TriState.UNKNOWN);
            collision.lavaAtFeet(TriState.UNKNOWN);
        }
    }

    // Entity.baseTick, ahead of LivingEntity.aiStep before 26.3
    private boolean seeksFluidsFirst(TrackedEntity mount) {
        boolean placedBefore = placedId == mount.id() && placedAt == ticks.count() - 1;
        return !interpolatesFirst && placedBefore && !mount.position().ridden().putByServerIn(ticks.count());
    }

    private static void mayHitWall(BlockCollision collision) {
        for (Direction side : HORIZONTAL) {
            collision.collides(side, collision.collides(side).or(TriState.UNKNOWN));
        }
    }

    private boolean mayBeStopped(MutableBox area) {
        return mayCollide.test(area) || !collisionQuery.fits(area).isTrue();
    }
}
