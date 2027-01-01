/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision.vehicle;

import ac.rook.core.entity.Entities;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.simulation.environment.collision.EntityColliders;
import ac.rook.core.simulation.environment.collision.StepUp;
import ac.rook.core.simulation.environment.vehicle.VehicleSize;
import ac.rook.core.simulation.input.vertical.Jump;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.tick.vehicle.TickVehicle;
import ac.rook.core.simulation.travel.air.AirTravel;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.simulation.vehicle.ridden.RiddenCamel;
import ac.rook.core.simulation.vehicle.ridden.RiddenTravel;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.core.world.collision.inside.InsideBlocks;
import ac.rook.core.world.collision.support.SupportedMove;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.release.Protocol;
import org.jspecify.annotations.Nullable;

public final class VehicleSurroundings {

    private static final int NONE = Integer.MIN_VALUE;

    private final BlockCollisionQuery collisionQuery;
    private final Entities entities;
    private final EntityColliders colliders;
    private final StepUp stepUp;
    private final BoatSurroundings boatSurroundings;
    private final InterpolationSurroundings interpolationSurroundings;
    private final MovedBox box = new MovedBox();
    private final SupportedMove move = new SupportedMove();
    private final MutableBox passed = MutableBox.empty();
    private final MutableBox highest = MutableBox.empty();
    private final Location corner = new Location();
    private final InsideBlocks dismountedInside = new InsideBlocks();
    private @Nullable TrackedEntity vehicle;
    private int drivenId = NONE;
    private boolean drivenBefore;
    private boolean boat;

    public VehicleSurroundings(
            BlockCollisionQuery collisionQuery,
            PacketWorld world,
            Entities entities,
            ClientTicks ticks,
            Protocol protocol) {
        this.collisionQuery = collisionQuery;
        this.entities = entities;
        this.colliders = new EntityColliders(entities, this::mayCollide);
        this.stepUp = new StepUp(collisionQuery, colliders);
        this.interpolationSurroundings =
                new InterpolationSurroundings(collisionQuery, this::mayCollide, box, ticks, protocol);
        this.boatSurroundings = new BoatSurroundings(collisionQuery, world, protocol);
    }

    public void applyTo(Tick tick, TrackedEntity vehicle, VehicleSize size) {
        this.vehicle = vehicle;
        this.boat = tick.mover() == Mover.BOAT;
        BlockCollision collision = tick.collision();
        tick.vehicle()
                .ticked(collisionQuery.ticksAt(
                        tick.previous().x(), tick.previous().z()));
        updateBoxes(tick, size);
        findUnsent(tick);
        collisionQuery.cache(box);
        updateMove(tick, vehicle.id() == drivenId);
        collisionQuery.collect(box, move, collision);
        // Entity.move finds no support where it does not land, and Strider.floatStrider puts it on the ground after
        // that
        if (tick.putOnLava()) {
            collisionQuery.includeSpeedInAir(move.to(), collision.ground().speed());
        }
        if (tick.vehicle().mount().ticks() == 1) {
            findPassed(vehicle, size, collision);
        }
        drivenId = vehicle.id();
        drivenBefore = true;
        dismountedInside.set(collision.inside());
        collision.putBack().clear();
        if (!tick.mover().climbs()) {
            collision.climbable().before(TriState.FALSE).after(TriState.FALSE);
        }
        if (boat) {
            boatSurroundings.collect(tick, box.last());
        }
        if (tick.previous().onGround()) {
            findCeiling(tick, collision);
        }
        if (tick.mover() == Mover.STRIDER) {
            collisionQuery.findLavaSides(box, collision);
        }
        colliders.collect(box, collision);
        interpolationSurroundings.collect(tick, vehicle, size, collision);
        stepUp.collect(tick, box, collision);
        if (tick.stayedLevel()) {
            findRiseStops(tick, collision);
        }
        entities.shellsPushOn(box.bounds(), collision.pushed());
        stepUp.collectLandingBeforePush(tick, box, collision);
        stepUp.collectStepWithPush(tick, box, collision);
        collision.entered(startKnown(tick) && collision.pushed().isZero() && collisionQuery.entered(box));
        tick.entityPush().clear();
        tick.spin().mayBounce(false);
        collisionQuery.clearCache();
        if (!tick.vehicle().mayInterpolate() && !tick.vehicle().mounting()) {
            interpolationSurroundings.placed(vehicle, tick.current());
        }
    }

    private void updateBoxes(Tick tick, VehicleSize size) {
        size.box(tick.previous(), box.last());
        size.box(tick.current(), box.now());
        size.smallestBox(tick.previous(), box.smallestLast());
        size.smallestBox(tick.current(), box.smallestNow());
    }

    private static boolean startKnown(Tick tick) {
        return !tick.vehicle().unsentMove()
                && !tick.vehicle().mayInterpolate()
                && !tick.vehicle().mounting();
    }

    public void stopDriving(Tick tick) {
        drivenBefore = false;
        tick.vehicle().uncontrolledMount().clear();
    }

    public void applyUncontrolled(Tick tick, TrackedEntity mount, VehicleSize size) {
        interpolationSurroundings.applyUncontrolled(tick, mount, size);
    }

    private void findUnsent(Tick tick) {
        boolean unsent = !boat && tick.vehicle().hasTwoMoves();
        double speed = tick.attributes().movementSpeed().max();
        double reach = unsent ? speed * RiddenTravel.GROUND_TICKS : 0.0;
        box.unsentReach(reach);
        passed.set(box.bounds()).inflate(reach, 0.0, reach);
        tick.vehicle().mayPassFluid(unsent && collisionQuery.mayTouchFluid(passed));
    }

    // Entity.applyEffectsFromBlocks, which a mount nobody rides runs as well
    private void findPassed(TrackedEntity mount, VehicleSize size, BlockCollision collision) {
        PossiblePosition from = mount.position().ridden().driven().mount().within();
        size.box(corner.position(from.minX(), from.minY(), from.minZ()), passed);
        size.box(corner.position(from.maxX(), from.maxY(), from.maxZ()), highest);
        collisionQuery.findInside(passed.minmax(highest), collision.previousInside());
        if (mount.id() == drivenId) {
            collision.previousInside().mayStillHold(dismountedInside);
        }
    }

    private void findCeiling(Tick tick, BlockCollision collision) {
        double jump = RiddenCamel.DASH_VERTICAL_MOMENTUM
                * Jump.maxPower(tick, tick.vehicle().ridden().jumpScale());
        double rise = Math.max(boat ? 0.0 : jump, Math.max(tick.knockbacks().maxUpward(), tick.carriedRise()));
        rise = rise > 0.0 ? rise + Jump.SWIM_UP : 0.0;
        collision.ceilingSearch(rise);
        if (rise > 0.0 && tick.stayedLevel()) {
            collisionQuery.findLowerCeiling(box, rise, collision);
        }
    }

    private void findRiseStops(Tick tick, BlockCollision collision) {
        if (tick.vehicle().ridden().jumps().canBeTrue()) {
            float scale = tick.vehicle().ridden().jumpScale();
            boolean dashes = tick.mover() == Mover.CAMEL;
            double power = dashes ? RiddenCamel.DASH_VERTICAL_MOMENTUM : 1.0;
            double fall = dashes ? tick.attributes().gravity().max() * AirTravel.VERTICAL_AIR_DRAG : 0.0;
            double min = power * Jump.minPower(tick, scale) - fall;
            stepUp.collectRiseStops(tick, box, min, power * Jump.maxPower(tick, scale), collision);
        }
        stepUp.collectCarriedRiseStops(tick, box, collision);
    }

    private void updateMove(Tick tick, boolean drivenEarlier) {
        Location from = tick.previous();
        Location to = tick.current();
        TickVehicle ridden = tick.vehicle();
        move.nextTick();
        move.from().set(from.x(), from.y(), from.z(), from.x(), from.y(), from.z());
        move.to().set(to.x(), to.y(), to.z(), to.x(), to.y(), to.z());
        move.onGround(to.onGround())
                .certain(!ridden.mounting() && !ridden.mayInterpolate() && !ridden.teleporting())
                .mayStandOnLava(tick.mover() == Mover.STRIDER);
        if (!drivenEarlier || !drivenBefore || !move.certain()) {
            passed.set(box.bounds()).inflate(box.unsentReach(), 0.0, box.unsentReach());
            // a mount that is not driven for a while still has the block of its last move
            move.supportBefore()
                    .within(drivenEarlier ? passed.minmax(move.supportBefore().area()) : passed);
        }
    }

    private boolean mayCollide(AxisAlignedBox box) {
        if (vehicle == null) {
            return false;
        }
        return boat ? entities.mayCollideBoat(box, vehicle) : entities.mayCollide(box, vehicle);
    }
}
