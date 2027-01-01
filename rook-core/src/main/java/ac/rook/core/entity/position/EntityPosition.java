/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position;

import ac.rook.core.entity.EntityPush;
import ac.rook.core.entity.dimensions.TrackedDimensions;
import ac.rook.core.entity.interpolation.EntityInterpolation;
import ac.rook.core.entity.interpolation.InterpolatedTypes;
import ac.rook.core.entity.interpolation.flight.CulledPath;
import ac.rook.core.entity.interpolation.flight.Flight;
import ac.rook.core.entity.interpolation.flight.FlightHandler;
import ac.rook.core.entity.interpolation.handler.InterpolationHandlers;
import ac.rook.core.entity.position.ridden.RiddenPosition;
import ac.rook.core.entity.riding.Riding;
import ac.rook.core.entity.tracker.PlayerContext;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PositionCodec;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.vehicle.mount.HeldRod;
import ac.rook.core.player.replica.vehicle.move.SentVehicleMove;
import ac.rook.core.player.replica.vehicle.move.VehicleMoves;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.clientbound.entity.spawn.AddEntity;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

public final class EntityPosition {

    public static final double PISTON_PUSH = 0.51; // PistonMovingBlockEntity.moveCollidedEntities, 0.5 + PUSH_OFFSET

    private final EntityUpdates updates;
    private final @Nullable Flight flight;
    private final EntityInterpolation interpolation;

    @Getter
    private final PositionCodec codec = new PositionCodec();

    private final EntityType type;
    private final PlayerContext player;
    private final Riding riding;
    private final BoundedMoves boundedMoves;
    private final TrackedDimensions dimensions;
    private final @Nullable OwnMotion ownMotion; // null for what the client moves only to where it is sent
    private final ClientTicks ticks;
    private final Transactions transactions;
    private final PossiblePosition position = new PossiblePosition();
    private final int interpolationTicks;
    private final boolean attachedToBlock;
    private final boolean mayBeControlled;
    private final EntityYaw yaw = new EntityYaw();
    private final YawRange anyYaw = new YawRange();

    @Getter
    private final StandingPosition standing;

    @Getter
    @Setter
    private @Nullable BlockPosition sleepingPos;

    @Getter
    private boolean resolving;

    private @Nullable RiddenPosition ridden;

    public EntityPosition(
            EntityType type, AddEntity added, PlayerContext player, Riding riding, TrackedDimensions dimensions) {
        this.interpolationTicks = player.interpolatedTypes().interpolationTicks(type);

        this.type = type;
        this.player = player;
        this.updates = new EntityUpdates(added.x(), added.y(), added.z());
        this.flight = Flight.flies(type) ? new Flight(type, added, player.flightPath(), player.data()) : null;
        this.interpolation = interpolation(type, position.set(added.x(), added.y(), added.z()), player);
        this.riding = riding;
        this.boundedMoves = new BoundedMoves(type, player, interpolation, updates, dimensions);
        this.ticks = player.ticks();
        this.transactions = player.transactions();
        this.dimensions = dimensions;
        this.ownMotion = OwnMotion.TYPES.contains(type)
                ? new OwnMotion(added, player.data().updateInterval(type), ticks, transactions)
                : null;
        this.attachedToBlock = InterpolatedTypes.attachedToBlock(type);
        this.standing = new StandingPosition(
                interpolation, updates, boundedMoves, riding, ticks, attachedToBlock, type.equals(EntityType.SHULKER));
        this.mayBeControlled = player.ridingRules().mayHaveControllingPassenger(type);

        codec.setBase(added.x(), added.y(), added.z());
        motionSent(added.motionX(), added.motionY(), added.motionZ());
        yaw.added(added.rotation().yaw());
        if (flight != null) {
            interpolation.add(new EntityUpdate.Motion(
                    added.motionX(), added.motionY(), added.motionZ(), false, player.ping(), player.tick()));
        }
        boundedMoves.widen(currentTick());
    }

    private EntityInterpolation interpolation(EntityType type, PossiblePosition at, PlayerContext player) {
        InterpolationHandlers handlers = player.handlers();
        return new EntityInterpolation(
                flight != null ? FlightHandler.notAdded(flight, at) : handlers.create(type, at),
                (from, target) ->
                        flight != null ? FlightHandler.lost(flight, from) : handlers.create(type, from, target),
                updates,
                player.updateTicks(),
                player.ticks().rate(),
                player.maxHandlers(),
                player.ticks().count());
    }

    public RiddenPosition ridden() {
        if (ridden == null) {
            ridden = new RiddenPosition(type, player, riding, interpolation, updates, yaw);
        }
        return ridden;
    }

    private long currentTick() {
        return ticks.entityTick();
    }

    public PossiblePosition now() {
        return at(currentTick());
    }

    public PossiblePosition at(long tick) {
        boundedMoves.widen(tick);
        interpolation.advanceTo(tick);
        if (interpolation.atRest()) {
            yaw.rest(tick);
        }
        boolean mayStand = riding.mayStandIn(tick);
        resolving = true;
        riding.seatsInto(mayStand ? standingAt(tick) : position, mayStand, tick);
        resolving = false;
        return attachedToBlock ? position.floor() : position;
    }

    private PossiblePosition standingAt(long tick) {
        VehicleMoves moves = riding.drivingMoves();
        boolean pushed = boundedMoves.pistonMayPush();
        boolean certainlyDriven = moves != null && !riding.mayBeUncontrolled();
        // its own motion in the last tick of an interpolation is known only from the next move
        boolean movedUnsent = !interpolation.position(position).isPoint();
        if (certainlyDriven && interpolation.atRest() && !movedUnsent) {
            return ridden().collectPositions(moves, position, false, pushed, tick);
        }
        if (onlyBoundsKnown(moves)) {
            updates.boundsBeyond(PISTON_PUSH, position);
        } else {
            interpolation.position(position);
        }
        return moves != null ? ridden().collectPositions(moves, position, true, pushed, tick) : position;
    }

    private boolean onlyBoundsKnown(@Nullable VehicleMoves moves) {
        boolean mayBeDrivenUnsent = moves == null && riding.mayBeDrivenByPlayer();
        return mayBeDrivenUnsent || boundedMoves.onlyBoundsKnown();
    }

    public Box interpolatedPosition() {
        return interpolation.position(new PossiblePosition()).toBox();
    }

    public int handlers() {
        return interpolation.handlers();
    }

    public boolean serverPositionsSince(long nanos, PossiblePosition into) {
        if (!riding.vehicleCertain() || !riding.mayStandAlone()) {
            return false;
        }
        interpolation.tightenBounds();
        return RecentPositions.since(
                nanos - interpolationTicks * TickRate.DEFAULT_INTERVAL, updates, transactions, into);
    }

    // where the server had it last, the one the client may not have yet
    public PossiblePosition newestServerPosition(PossiblePosition into) {
        return RecentPositions.newest(updates, into) ? into : into.set(now());
    }

    // whether the client certainly has it where the server last sent it
    public boolean atServerPosition() {
        interpolation.advanceTo(currentTick());
        return interpolation.atRest() && codec.isBase(interpolation.position(position));
    }

    public PossiblePosition bounds() {
        interpolation.tightenBounds();
        return updates.bounds();
    }

    public PossiblePosition currentBounds() {
        interpolation.advanceTo(currentTick());
        return updates.bounds();
    }

    // Entity.startRiding ends no interpolation: LivingEntity.aiStep moves a rider along it and pushes from there, and
    // only then Entity.rideTick puts it on its seat
    public boolean intersects(AxisAlignedBox box) {
        long tick = currentTick();
        boolean standingIntersects = riding.mayStandIn(tick - interpolationTicks) && boundedMoves.intersects(box, tick);
        return standingIntersects || riding.seatIntersects(box, tick);
    }

    // also where its own motion can have taken it since the server sent it last
    public boolean mayHaveReached(AxisAlignedBox box) {
        return intersects(box) || ownMotion != null && ownMotion.mayHaveReached(box, bounds(), dimensions);
    }

    public void onApproach(@Nullable Runnable listener) {
        updates.onApproach(listener);
    }

    public boolean isClearOf(AxisAlignedBox box) {
        return boundedMoves.isClearOf(box);
    }

    // LocalPlayer.sendChanges sends the move of the root vehicle alone
    public YawRange yaws(long tick) {
        if (riding.mayBeDrivenByPlayer() && riding.mayRide()) {
            return anyYaw;
        }
        VehicleMoves moves = riding.drivingMoves();
        if (moves != null) {
            return ridden().yaws(moves, tick);
        }
        SentVehicleMove first = riding.firstMove();
        return first != null ? ridden().yaws(first, tick) : riding.riderYaws(yaw.range(), tick);
    }

    public YawRange previousRiderYaws(long tick, YawRange into) {
        return yaw.tickBefore(tick, into);
    }

    public void update(EntityData data, long tick) {
        boundedMoves.update(data, tick);
    }

    public boolean movableByBlocks() {
        return boundedMoves.movableByBlocks();
    }

    public void pushedByLid(Box opened, @Nullable Direction facing) {
        boundedMoves.pushedByLid(opened, facing, currentTick());
    }

    public void pistonMoved(Box blocks) {
        if (intersects(blocks)) {
            if (ridden != null) {
                ridden.uncontrolledMotion().fallUnknown();
            }
            boundedMoves.pistonMoved(currentTick());
        }
    }

    public void motionSent(double x, double y, double z) {
        if (ownMotion != null) {
            ownMotion.sent(x, y, z);
        }
        if (mayBeControlled) {
            ridden().uncontrolledMotion().sent(Vector3d.of(x, y, z));
        }
    }

    public void pushedByPlayer(EntityPush push) {
        if (mayBeControlled) {
            ridden().uncontrolledMotion().push(push);
        }
    }

    public void rotatedByMount() {
        yaw.unknown();
    }

    public CulledPath culledPath() {
        return flight != null ? interpolation.culledPath().copy() : CulledPath.NONE;
    }

    public boolean flies() {
        return flight != null;
    }

    // Player.deflectProjectile, which a client does itself at its attack
    public void rotatedByPlayer() {
        if (flight != null && flight.rotatedByPlayer()) {
            interpolation.advanceTo(currentTick());
            interpolation.rotated();
        }
    }

    public void fly() {
        interpolation.advanceTo(currentTick());
        if (flight != null && interpolation.handlers() == 0) {
            interpolation.placeWithin(position.set(updates.bounds()).inflate(flight.maxSpeed()));
        }
    }

    public void placeWithin(PossiblePosition box) {
        interpolation.placeWithin(box);
    }

    public void drivenByOther() {
        if (ridden != null) {
            ridden.fallUnknownOnArrival();
        }
    }

    public void updateDriven(EntityUpdate update, @Nullable HeldRod rod) {
        ridden().drivenUpdateSent(update, rod);
        boolean wasAtRest = interpolation.atRest();
        interpolation.addToDriven(update);
        boundedMoves.widen(currentTick());
        yaw.update(update, wasAtRest, currentTick());
    }

    public void update(EntityUpdate update) {
        if (ownMotion != null) {
            ownMotion.moved();
        }
        if (ridden != null) {
            ridden.updateSent(update);
        }
        boolean wasAtRest = interpolation.add(update);
        yaw.update(update, wasAtRest, currentTick());
        boundedMoves.widen(currentTick());
    }
}
