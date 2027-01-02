/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position.ridden;

import ac.rook.core.entity.interpolation.EntityInterpolation;
import ac.rook.core.entity.interpolation.InterpolatedTypes;
import ac.rook.core.entity.position.EntityYaw;
import ac.rook.core.entity.position.YawRange;
import ac.rook.core.entity.riding.Riding;
import ac.rook.core.entity.riding.RidingRules;
import ac.rook.core.entity.tracker.PlayerContext;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Area;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.vehicle.mount.HeldRod;
import ac.rook.core.player.replica.vehicle.move.SentVehicleMove;
import ac.rook.core.player.replica.vehicle.move.VehicleMoves;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.EntityType;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

// where a vehicle is from the mount of the player to the dismount, by the moves of its rider and those of the server
public final class RiddenPosition {

    private static final long NEVER = Long.MIN_VALUE;

    private final EntityInterpolation interpolation;
    private final EntityYaw yaw;
    private final Riding riding;
    private final ClientTicks ticks;
    private final Transactions transactions;
    private final boolean slowedInLastTick;

    @Getter
    private final DrivenInterpolation driven;

    @Getter
    private final UncontrolledMotion uncontrolledMotion;

    private @Nullable Vector3d validMove;
    private long movesBefore;
    private long mountedAt = NEVER;
    private TriState interpolated = TriState.FALSE;
    private long interpolatedAt;
    private long uncontrolledAt = NEVER;
    private long putAt = NEVER;
    private long updatedAt = NEVER; // the last one of the server that the client took without steering it

    public RiddenPosition(
            EntityType type,
            PlayerContext player,
            Riding riding,
            EntityInterpolation interpolation,
            EntityUpdates updates,
            EntityYaw yaw) {
        this.interpolation = interpolation;
        this.yaw = yaw;
        this.riding = riding;
        this.ticks = player.ticks();
        this.transactions = player.transactions();
        InterpolatedTypes types = player.interpolatedTypes();
        RidingRules rules = player.ridingRules();
        this.slowedInLastTick = types.slowedInLastTick();
        this.driven = new DrivenInterpolation(
                player.updateTicks(),
                updates,
                types.interpolationTicks(type),
                rules.vehicleBeforeBlockEntities(),
                rules.interpolatesToFixedTarget());
        this.uncontrolledMotion =
                new UncontrolledMotion(ticks, transactions, rules.interpolatesToFixedTarget(), types.boat(type));
    }

    private long currentTick() {
        return ticks.entityTick();
    }

    // the client gets on where its vehicle is by then, behind every update sent before
    public void mountSent() {
        if (!riding.mayBeDrivenByPlayer()) {
            mounted();
        }
        transactions.queueToPrePing(() -> {
            mounted();
            mountedAt = currentTick();
            movesBefore = riding.movesSent();
        });
        transactions.queueToPostPing(() -> {
            driven.mount().received(at(currentTick()), currentTick());
            driven.mount().yaws().include(yaw.range());
        });
    }

    public int ticksSinceMount(long tick) {
        return mountedAt == NEVER ? 0 : (int) (tick - mountedAt);
    }

    private void mounted() {
        validMove = null;
        interpolation.advanceTo(currentTick());
        interpolation.position(driven.mount().from());
        driven.mayStart();
        driven.mount().start(interpolation.atRest());
        driven.mount().yaws().set(yaw.range());
    }

    public void dismountSent() {
        transactions.queueToPrePing(this::placeAtLastMove);
        transactions.queueToPostPing(() -> dismounted(currentTick()));
    }

    private void dismounted(long tick) {
        interpolation.advanceTo(tick);
        if (hasMoved()) {
            yaw.resetTo(riding.lastMove().yaw());
        } else if (driven.mount().receivedIn(tick)) {
            interpolation.placeWithin(driven.mount().from());
        }
    }

    private boolean hasMoved() {
        return riding.lastMove() != null && riding.movesSent() > movesBefore;
    }

    private void placeAtLastMove() {
        if (!hasMoved()) {
            return;
        }
        SentVehicleMove last = riding.lastMove();
        Vector3d sent = Vector3d.of(last.x(), last.y(), last.z());
        if (!sent.equals(validMove)) {
            placeAt(sent, currentTick());
        }
    }

    public void interpolateTo(Location sent, Area motion, long tick) {
        Rotation rotation = new Rotation(sent.yaw(), sent.pitch());
        interpolation.driven(new PossiblePosition(sent.x(), sent.y(), sent.z()), rotation, motion, tick);
        validMove = Vector3d.of(sent.x(), sent.y(), sent.z());
    }

    public void placeAt(Location sent, long tick) {
        placeAt(Vector3d.of(sent.x(), sent.y(), sent.z()), tick);
    }

    private void placeAt(Vector3d sent, long tick) {
        interpolation.placeAt(new PossiblePosition(sent.x(), sent.y(), sent.z()), tick);
        validMove = sent;
    }

    public void moveInvalid() {
        validMove = null;
    }

    public void putByServer(Location to, long tick) {
        driven.putByServer(to.x(), to.y(), to.z(), tick);
        placeAt(to, tick);
    }

    public void putByServer(SentVehicleMove response) {
        placeAtLastMove();
        driven.putByServer(response.x(), response.y(), response.z(), currentTick());
        putAt = currentTick();
    }

    // ClientPacketListener.handleMoveVehicle, ahead of the ticks of the entities
    public boolean putByServerIn(long tick) {
        return putAt == tick;
    }

    // LocalPlayer.tick sends a mount it controls each tick. Without a saddle or a stick the server still moves it,
    // and the player takes over from there
    public void tickUncontrolled(long tick) {
        interpolation.advanceTo(tick);
        interpolation.position(driven.mount().from());
        driven.mount().startUncontrolled(interpolation.interpolating().isFalse(), tick);
        driven.mount().yaws().set(yaw.range());
        uncontrolledAt = tick;
        movesBefore = riding.movesSent();
    }

    // the server takes it over under a rider who stays on
    public void loseControl(long tick) {
        loseControl(riding.lastMove(), tick);
    }

    public void lostControlBefore(long tick) {
        loseControl(riding.moveBefore(), tick);
        tickUncontrolled(tick);
    }

    private void loseControl(@Nullable SentVehicleMove last, long tick) {
        driven.mount().controlLost(tick);
        // ClientPacketListener.handleMoveEntity leaves a vehicle the player controls where it is
        if (driven.mount().receivedIn(tick)) {
            interpolation.placeWithin(driven.mount().from());
            return;
        }
        if (last != null) {
            interpolation.advanceTo(tick);
            if (!Vector3d.of(last.x(), last.y(), last.z()).equals(validMove)) {
                interpolation.placeWithin(new PossiblePosition(last.x(), last.y(), last.z()));
            }
            yaw.resetTo(last.yaw());
        }
    }

    public PossiblePosition at(long tick) {
        interpolation.advanceTo(tick);
        return interpolation.position(new PossiblePosition());
    }

    public boolean mayInterpolate(long tick) {
        interpolation.advanceTo(tick);
        return interpolation.interpolating().canBeTrue();
    }

    public boolean interpolates() {
        return !interpolation.atRest();
    }

    // to where the server moved it while nobody steered it, even if that was for less than a tick
    public boolean interpolatesUnderDriver(long tick) {
        if (tick > updatedAt + 1
                || putByServerIn(tick)
                || driven.mount().mayInterpolate(tick)
                || driven.teleportActive(tick)) {
            return false;
        }
        interpolation.advanceTo(tick);
        return interpolation.interpolating().isTrue();
    }

    // LivingEntity.aiStep, which slows a mount in the last tick of its interpolation from 26.3
    public TriState undragged(long tick) {
        interpolation.advanceTo(tick);
        TriState before = tick == interpolatedAt + 1 ? interpolated : TriState.FALSE;
        interpolated = interpolation.interpolating();
        interpolatedAt = tick;
        TriState undragged = slowedInLastTick ? interpolated : interpolated.or(before);
        return driven.mount().mayGoOnUncontrolled(tick) ? undragged.or(TriState.UNKNOWN) : undragged;
    }

    public boolean sendsLastMotion(long tick) {
        return !putByServerIn(tick) && !putByServerIn(tick - 1) && driven.sendsLastMotion(tick);
    }

    public PossiblePosition collectPositions(
            VehicleMoves moves, PossiblePosition into, boolean include, boolean pushed, long tick) {
        return driven.collectPositions(moves, into, include, pushed, tick);
    }

    // InterpolationHandler.interpolate turns what nobody steers to where the server has it
    public YawRange yaws(VehicleMoves moves, long tick) {
        YawRange yaws = driven.yaws(moves.previous(), moves.current(), riding.mayBeUncontrolled(), tick);
        if (interpolates() || tick <= uncontrolledAt + 1) {
            if (interpolation.atRest()) {
                yaw.rest(tick);
            }
            yaws.include(yaw.range());
        }
        return yaws;
    }

    public YawRange yaws(SentVehicleMove first, long tick) {
        return driven.yaws(first, first, riding.mayBeUncontrolled(), tick);
    }

    // one the client may leave, as it has the player as the driver
    public void drivenUpdateSent(EntityUpdate update, @Nullable HeldRod rod) {
        if (rod == null) {
            driven.followed(update);
        } else {
            transactions.queueToPrePing(() -> {
                driven.mayArrive(rod, currentTick());
                if (!hasMoved() && rod.held()) { // later ones follow from the tick it was driven in
                    interpolation.ignore(update);
                }
            });
            transactions.queueToPostPing(() -> driven.arrived(rod, currentTick()));
        }
        interpolationSent();
    }

    public void updateSent(EntityUpdate update) {
        boolean teleport = update instanceof EntityUpdate.Teleport;
        VehicleMoves moves = teleport ? riding.drivingMoves() : null;
        if (moves != null) {
            driven.teleported(update, moves);
        } else if (riding.drivenByPlayerOnServer()) {
            transactions.queueToPrePing(() -> updatedAt = currentTick());
        }
        if (teleport) { // Entity.teleportSetPosition, with a motion
            fallUnknownOnArrival();
        }
        driven.followed(update);
        interpolationSent();
    }

    private void interpolationSent() {
        if (riding.drivenByPlayerOnServer()) {
            transactions.queueToPrePing(driven::mayStart);
            transactions.queueToPostPing(() -> driven.started(currentTick()));
        }
    }

    // LivingEntity.travelRidden stops it for as long as another player drives it
    public void fallUnknownOnArrival() {
        transactions.queueToPrePing(uncontrolledMotion::fallUnknown);
        transactions.queueToPostPing(uncontrolledMotion::fallUnknown);
    }
}
