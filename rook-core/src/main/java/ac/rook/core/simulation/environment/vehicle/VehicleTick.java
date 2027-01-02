/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle;

import ac.rook.core.entity.EntityPush;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.position.YawRange;
import ac.rook.core.entity.position.ridden.MountInterpolation;
import ac.rook.core.entity.tracker.EntityDataTracker;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.environment.knockback.VehicleKnockbacks;
import ac.rook.core.simulation.environment.modifier.BoatValues;
import ac.rook.core.simulation.environment.player.input.ImmobileInput;
import ac.rook.core.simulation.environment.player.input.RiderInput;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.environment.vehicle.mount.MountTick;
import ac.rook.core.simulation.environment.vehicle.mount.StriderFloat;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.player.PossibleInputs;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.vehicle.DeltaRotation;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

public final class VehicleTick {

    private final RookPlayer player;
    private final PlayerSize playerSize;
    private final VehicleSize size = new VehicleSize();
    private final BoatValues boatValues = new BoatValues();
    private final MountTick mountTick;
    private final DrivenVehicle drivenVehicle;
    private final DrivenPosition drivenPosition;
    private final DismountSeat dismountSeat;
    private final StriderFloat striderFloat;
    private final Mounting mounting = new Mounting();
    private final VehicleKnockbacks vehicleKnockbacks;
    private final VehicleTeleports teleports;
    private final ImmobileInput immobileInput = new ImmobileInput();
    private final RiderInput riderInput = new RiderInput();
    private final MutableBox box = MutableBox.empty();
    private final Location moveStart = new Location();
    private final Location seatMiddle = new Location();
    private boolean wasOnFoot = true;

    public VehicleTick(RookPlayer player, BlockCollisionQuery collisionQuery, PlayerSize playerSize) {
        this.player = player;
        this.playerSize = playerSize;
        this.mountTick = new MountTick(player);
        this.drivenVehicle = new DrivenVehicle(player, mountTick, mounting);
        this.drivenPosition = new DrivenPosition(player.ticks());
        this.dismountSeat = new DismountSeat(
                player.vehicle(), player.positions(), player.ticks(), new SeatBlocks(collisionQuery, playerSize));
        this.striderFloat = new StriderFloat(collisionQuery);
        this.vehicleKnockbacks = new VehicleKnockbacks(player.vehicle().updates());
        this.teleports = new VehicleTeleports(vehicleKnockbacks, mounting);
    }

    public @Nullable TrackedEntity applyTo(Tick tick) {
        TrackedEntity moved = drivenVehicle.moved();
        Mover mover = moved == null ? Mover.PLAYER : drivenVehicle.moverOf(moved);
        if (moved != null && mover.vehicle()) {
            applyDriven(tick, moved, mover);
        } else if (drivenVehicle.unsentMove()) {
            applyUnsentMove(tick);
            return null;
        } else {
            applyPlayerMove(tick);
        }
        return drivenVehicle.entity();
    }

    private void applyUnsentMove(Tick tick) {
        tick.vehicle().passenger(TriState.TRUE).moved(false).unsentMove(true).uncontrolled(false);
        tick.mover(Mover.PLAYER);
        tick.startSent(true);
        applyKnockbacks(tick, drivenVehicle.entity());
    }

    private void applyDriven(Tick tick, TrackedEntity vehicle, Mover mover) {
        boolean first = drivenVehicle.isNew(vehicle);
        boolean uncontrolled = vehicle == drivenVehicle.uncontrolled();
        if (first && satOn(vehicle) || uncontrolled) {
            vehicle.position().ridden().tickUncontrolled(player.ticks().count());
            player.vehicle().updates().uncontrolled();
        }
        mounting.update(
                vehicle.position().ridden(),
                first,
                player.clientLoad().loadedLastTick(),
                player.ticks().count());
        applyStart(tick, vehicle, first, uncontrolled);
        applyServerMoves(tick, vehicle);
        applyVehicleTick(tick, vehicle, mover);
        if (mover == Mover.BOAT) {
            boatValues.applyTo(tick);
        } else {
            applyMount(tick, vehicle, first);
        }
        tick.attributes().noGravity(vehicle.noGravity());
        vehicleKnockbacks.applyTo(
                tick, vehicle.id(), tick.vehicle().height(), sizeOf(vehicle).box(tick.previous(), box));
        mounting.tickEnd();
        drivenVehicle.drove(vehicle, tick);
        if (vehicle.ground() != null) {
            vehicle.ground().steered(tick.current().onGround());
        }
        dismountSeat.driving();
        wasOnFoot = false;
    }

    private void applyStart(Tick tick, TrackedEntity vehicle, boolean first, boolean uncontrolled) {
        boolean mayHaveFloated = EntityType.STRIDER.equals(vehicle.type());
        if (first) {
            drivenVehicle.startAtMount();
            mayHaveFloated = striderFloat.mounted(vehicle, player.ticks().count());
            teleports.clear();
        } else if (uncontrolled) {
            drivenVehicle.startWhereServerMoved(
                    vehicle.position().ridden().driven().mount().from());
        }
        drivenVehicle.applyTo(tick);
        tick.vehicle().mayStartInAir(false);
        if (first || uncontrolled) {
            applyGround(tick, vehicle, mayHaveFloated);
        } else if (mounting.sentTicks() > 1) {
            applyEarlierGround(tick);
        }
    }

    private void applyServerMoves(Tick tick, TrackedEntity vehicle) {
        Location start = tick.previous();
        if (vehicleKnockbacks.applyMoves(start, vehicle.id())) {
            drivenVehicle.keepLastMove(tick.beforePrevious(), start);
            vehicle.position().ridden().putByServer(start, player.ticks().count());
            mounting.put();
        }
    }

    private void applyMount(Tick tick, TrackedEntity vehicle, boolean first) {
        mountTick.applyTo(tick, vehicle, first);
        SentPosition rider = player.positions().current();
        tick.vehicle().ridden().riderYaw(rider.yaw()).riderPitch(rider.pitch());
        vehicle.dimensions().poseChange().ridden(player.ticks().count(), EntityDataTracker.STAND_ANIM_TICKS);
        if (tick.vehicle().mayInterpolate()) {
            applyInterpolatedYaw(tick, vehicle, rider.yaw());
        }
    }

    // an interpolation sends the yaw it goes to, and what turns slowly is then anywhere between the one it had, that
    // and its rider's
    private static void applyInterpolatedYaw(Tick tick, TrackedEntity vehicle, float riderYaw) {
        if (DeltaRotation.followsRiderYaw(tick.mover())) {
            tick.current().yaw(riderYaw);
            return;
        }
        YawRange yaws = tick.vehicle().ridden().yaws();
        yaws.set(vehicle.position().ridden().driven().mount().yaws());
        yaws.rotateTo(tick.current().yaw());
        yaws.rotateTo(riderYaw);
    }

    private boolean satOn(TrackedEntity vehicle) {
        MountInterpolation mount = vehicle.position().ridden().driven().mount();
        return !mount.isPending() && !mount.mayInterpolate(player.ticks().count());
    }

    // ServerboundMoveVehiclePacket.fromEntity sends where an interpolation went a tick late, and the ground it is on by
    // then at once
    private static void applyEarlierGround(Tick tick) {
        boolean wasOnGround = tick.beforePrevious().onGround();
        if (wasOnGround != tick.previous().onGround()) {
            tick.previous().onGround(true);
            tick.vehicle().mayStartInAir(true);
        }
    }

    // Strider.floatStrider puts one that floats on lava on the ground, ridden or not
    private static void applyGround(Tick tick, TrackedEntity vehicle, boolean mayHaveFloated) {
        if (vehicle.ground() != null) {
            TriState onGround = vehicle.ground().onGround();
            if (mayHaveFloated) {
                onGround = onGround.or(TriState.UNKNOWN);
            }
            tick.previous().onGround(onGround.canBeTrue());
            tick.vehicle().mayStartInAir(onGround.isUnknown());
        }
    }

    private void applyVehicleTick(Tick tick, TrackedEntity vehicle, Mover mover) {
        VehicleSize box = sizeOf(vehicle);
        boolean teleporting = teleports.applyTo(tick, vehicle);
        tick.mover(mover);
        tick.vehicle().passenger(TriState.FALSE).moved(true).unsentMove(false).uncontrolled(false);
        tick.startSent(mounting.startSent());
        tick.vehicle()
                .id(vehicle.id())
                .dismounted(false)
                .teleporting(teleporting)
                .dying(vehicle.dying())
                .height(box.height());
        tick.vehicle().mount().ticks(mounting.mountingTicks()).unsentTicks(mounting.unsentTicks());
        tick.vehicle()
                .interpolation()
                .sentTicks(mounting.sentTicks())
                .remount(mounting.remountInterpolation())
                .ended(vehicle.position()
                        .ridden()
                        .driven()
                        .hasEnded(player.ticks().count()));
        tick.vehicle().lastMotion().set(drivenPosition.motion());
        tick.vehicle().mount().interpolation().set(mounting.interpolation());
        tick.teleports()
                .teleported(false)
                .wasTeleported(false)
                .positionPending(false)
                .landed(null);
        tick.positionSent(true);
        tick.spawn().newPlayer(false);
        tick.flight().flying(TriState.FALSE).stoppedFlying(false).fallFlying(TriState.FALSE);
        if (mover == Mover.BOAT) {
            tick.keys().set(tick.previousKeys()); // LocalPlayer.rideTick reads the keys itself
        } else {
            riderInput.applyTo(tick);
        }
        immobileInput.applyTo(tick.keys(), vehicle.dying()); // LivingEntity.aiStep
    }

    private void applyPlayerMove(Tick tick) {
        TriState riding = player.vehicle().riding();
        boolean positionSent = player.positions().current().positionSent();
        boolean onFoot = riding.isFalse() || riding.isUnknown() && positionSent;
        boolean dismounted = onFoot && !wasOnFoot;
        tick.mover(Mover.PLAYER);
        tick.vehicle()
                .passenger(onFoot ? TriState.FALSE : riding)
                .moved(player.vehicle().moves().current().sent())
                .unsentMove(false);
        TrackedEntity moved = player.vehicle().moved();
        if (player.vehicle().moves().current().sent() && moved != null) {
            moved.position()
                    .ridden()
                    .uncontrolledMotion()
                    .fallUnknown(); // it may have landed in a tick that is not simulated
        }
        TrackedEntity ridden = drivenVehicle.ridden();
        TrackedEntity uncontrolled = drivenVehicle.stillRidden();
        if (ridden != null && uncontrolled == null) {
            drivenPosition.left(ridden, player.simulation().result());
            striderFloat.left(ridden, drivenVehicle.last(), player.ticks().count());
        }
        tick.vehicle().uncontrolled(uncontrolled != null);
        tick.startSent(onFoot || uncontrolled != null);
        tick.vehicle().dismounted(dismounted).teleporting(false).mount().ticks(0);
        tick.vehicle().ridden().clear();
        if (onFoot) {
            dismountSeat.onFoot(tick, dismounted);
        } else {
            dismountSeat.passenger(tick, uncontrolled);
        }
        tick.vehicle().boat().clearStatus();
        wasOnFoot = onFoot;
        if (uncontrolled != null) {
            mounting.uncontrolled();
            player.vehicle().updates().uncontrolled();
            applyKnockbacks(tick, uncontrolled);
        }
        drivenVehicle.stopDriving(uncontrolled);
    }

    private void applyKnockbacks(Tick tick, TrackedEntity vehicle) {
        VehicleSize sizes = sizeOf(vehicle);
        vehicleKnockbacks.applyTo(tick, vehicle.id(), sizes.height(), sizes.box(drivenVehicle.last(), box));
    }

    public void riderTicked(PossibleInputs held, TriState otherCamera) {
        riderInput.tickEnd(held, otherCamera);
    }

    public @Nullable PossiblePosition leftSeat() {
        return dismountSeat.seat();
    }

    public void applySurroundings(Tick tick, TrackedEntity vehicle) {
        mounting.applySurroundings(tick);
        if (tick.mover().ridden()) {
            mountTick.applySurroundings(tick, vehicle);
        }
    }

    public void simulated(SimulationResult result) {
        TrackedEntity driven = drivenVehicle.entity();
        if (driven != null && result.mover().vehicle()) {
            drivenPosition.simulated(result, driven, drivenVehicle.last(), mounting.interpolation());
            if (driven.position().ridden().interpolates()) {
                dismountSeat.interpolated(driven, player.ticks().count());
            }
        }
        mountTick.simulated(result);
        pushRider(result.tick());
    }

    // Entity.rideTick stops the rider, and the entities that tick after it push it at its seat
    private void pushRider(Tick tick) {
        EntityPush push = tick.vehicle().seat().push();
        PossiblePosition seat = dismountSeat.seat();
        if (seat == null || !tick.mover().vehicle()) {
            push.set(tick.entityPush());
            push.mayNotPush();
        } else if (player.teams().neverPushed().isTrue()) {
            push.clear();
        } else {
            seatMiddle.position(seat.centerX(), seat.centerY(), seat.centerZ());
            player.entities()
                    .pushOn(
                            playerSize.largestBox(seatMiddle, box),
                            null,
                            player.vehicle().certainlyRidden(),
                            push);
        }
    }

    public void applyUncontrolled(Tick tick) {
        mountTick.uncontrolled(tick);
    }

    public @Nullable TrackedEntity uncontrolledMount(Tick tick) {
        boolean ridden = tick.vehicle().unsentMove() || tick.vehicle().uncontrolled();
        return ridden ? drivenVehicle.ridden() : null;
    }

    public boolean travels(TrackedEntity vehicle) {
        return drivenVehicle.moverOf(vehicle).vehicle();
    }

    public VehicleSize sizeOf(TrackedEntity vehicle) {
        size.update(vehicle);
        return size;
    }

    public boolean drives(TrackedEntity vehicle) {
        return vehicle == drivenVehicle.entity();
    }

    public @Nullable Location startOf(TrackedEntity vehicle) {
        if (!drives(vehicle)) {
            PossiblePosition place =
                    vehicle.position().ridden().at(player.ticks().count());
            return place.isPoint() ? moveStart.position(place.minX(), place.minY(), place.minZ()) : null;
        }
        moveStart.set(drivenVehicle.last());
        vehicleKnockbacks.applyMoves(moveStart, vehicle.id());
        return moveStart;
    }
}
