/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.vehicle;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.player.replica.vehicle.move.SentVehicleMove;
import ac.rook.core.simulation.environment.vehicle.mount.MountTick;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.vehicle.Mover;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

final class DrivenVehicle {

    private final RookPlayer player;
    private final MountTick mountTick;
    private final Mounting mounting;

    @Getter(AccessLevel.PACKAGE)
    private final Location last = new Location();

    private final Location beforeLast = new Location();

    @Getter(AccessLevel.PACKAGE)
    private @Nullable TrackedEntity entity;

    @Getter(AccessLevel.PACKAGE)
    private @Nullable TrackedEntity uncontrolled;

    private int unsentMoves;

    DrivenVehicle(RookPlayer player, MountTick mountTick, Mounting mounting) {
        this.player = player;
        this.mountTick = mountTick;
        this.mounting = mounting;
    }

    @Nullable
    TrackedEntity moved() {
        boolean mayHaveSwapped =
                unsentMove() && player.inventory().selectedSlot().sentThisTick();
        if (mayHaveSwapped
                || entity != null
                        && entity.position()
                                .ridden()
                                .interpolatesUnderDriver(player.ticks().count())) {
            loseControl();
        }
        TrackedEntity ridden = onlyVehicle();
        if (ridden == null || !mayBeDriven(ridden)) {
            unsentMoves = 0;
            return null;
        }
        SentVehicleMove move = player.vehicle().moves().current();
        if (move.sent() && !move.putByServer() || wasStationary(ridden)) {
            unsentMoves = 0;
            return ridden;
        }
        if (move.sent()) { // ClientPacketListener.handleMoveVehicle replies also for a mount the player does not steer
            last.position(move.x(), move.y(), move.z());
        }
        unsentMoves = ridden == entity && player.steering().certainlySteersWithRod() ? unsentMoves + 1 : 0;
        return unsentMoves > 1 ? ridden : null;
    }

    private void loseControl() {
        if (entity != null) {
            entity.position().ridden().lostControlBefore(player.ticks().count());
        }
        uncontrolled = entity;
        entity = null;
        mounting.uncontrolled();
    }

    private static boolean mayBeDriven(TrackedEntity ridden) {
        return ridden.riding().mayBeDrivenByPlayer() && ridden.riding().mayStandAlone();
    }

    private @Nullable TrackedEntity onlyVehicle() {
        Vehicle vehicle = player.vehicle();
        TrackedEntity found = null;
        for (int index = 0; index < vehicle.possibleCount(); index++) {
            TrackedEntity each = vehicle.possible(index);
            if (each != null && found != null && each != found) {
                return null;
            }
            found = each != null ? each : found;
        }
        return found;
    }

    private boolean wasStationary(TrackedEntity ridden) {
        if (ridden != entity) {
            return false;
        }
        boolean drives = player.vehicle().riding().isTrue() && !ridden.riding().mayBeUncontrolled();
        return drives && moverOf(ridden) == Mover.BOAT || player.steering().certainlySteers();
    }

    boolean unsentMove() {
        return unsentMoves > 0;
    }

    boolean isNew(TrackedEntity vehicle) {
        return vehicle != entity && vehicle != uncontrolled;
    }

    void startAtMount() {
        SentVehicleMove move = player.vehicle().moves().current();
        mounting.applyStart(last);
        last.yaw(move.yaw()).pitch(move.pitch()).onGround(move.onGround()).horizontalCollision(false);
        beforeLast.set(last);
    }

    void startWhereServerMoved(PossiblePosition place) {
        last.position(place.centerX(), place.centerY(), place.centerZ());
        beforeLast.position(last.x(), last.y(), last.z());
    }

    void applyTo(Tick tick) {
        SentVehicleMove move = player.vehicle().moves().current();
        tick.beforePrevious().set(beforeLast);
        tick.previous().set(last);
        tick.current()
                .position(move.x(), move.y(), move.z())
                .yaw(move.yaw())
                .pitch(move.pitch())
                .onGround(move.onGround())
                .horizontalCollision(false);
    }

    // Entity.absSnapTo leaves the motion, and with it AbstractBoat.lastYd
    void keepLastMove(Location before, Location start) {
        before.position(
                before.x() + start.x() - last.x(),
                before.y() + start.y() - last.y(),
                before.z() + start.z() - last.z());
    }

    void drove(TrackedEntity vehicle, Tick tick) {
        boolean onGround = entity == vehicle ? last.onGround() : tick.previous().onGround();
        beforeLast.set(tick.previous()).onGround(onGround);
        last.set(tick.current());
        entity = vehicle;
        uncontrolled = null;
    }

    @Nullable
    TrackedEntity ridden() {
        return entity != null ? entity : uncontrolled;
    }

    @Nullable
    TrackedEntity stillRidden() {
        TrackedEntity ridden = ridden();
        boolean sameVehicle = ridden != null
                && player.vehicle().riding().isTrue()
                && onlyVehicle() == ridden
                && moverOf(ridden) != Mover.BOAT;
        return sameVehicle ? ridden : null;
    }

    void stopDriving(@Nullable TrackedEntity stillRidden) {
        updateUncontrolled(onlyVehicle());
        uncontrolled = stillRidden;
        entity = null;
    }

    private void updateUncontrolled(@Nullable TrackedEntity ridden) {
        if (ridden == null || !ridden.riding().mayBeDrivenByPlayer() || moverOf(ridden) == Mover.BOAT) {
            return;
        }
        if (ridden == entity) {
            ridden.position().ridden().loseControl(player.ticks().count());
        }
        ridden.position().ridden().tickUncontrolled(player.ticks().count());
    }

    Mover moverOf(TrackedEntity vehicle) {
        return vehicle.boat() ? Mover.BOAT : mountTick.moverOf(vehicle);
    }
}
