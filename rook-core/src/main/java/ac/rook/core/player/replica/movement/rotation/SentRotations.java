/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.rotation;

import ac.rook.core.math.Degrees;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.user.ProtocolUser;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

public final class SentRotations {

    public static final float MAX_PITCH = 90.0F; // Entity.setXRot
    private static final float MAX_WRAP = 540.0F;
    private static final int ROUNDINGS = 4;

    private final Positions positions;
    private final Vehicle vehicle;
    private final UseRotations uses = new UseRotations();
    private final BoatLimit boatLimit;
    private float yRotLast;
    private float xRotLast;
    private boolean rotLastKnown;

    @Getter
    private boolean repeated;

    private int pendingPlayers;
    private boolean sentByNewPlayer;
    private int pendingRotations;
    private boolean serverRotatedThisTick;
    private boolean mayHaveBeenRotatedByVehicle;

    public SentRotations(Positions positions, Vehicle vehicle, ProtocolUser user) {
        this.positions = positions;
        this.vehicle = vehicle;
        this.boatLimit = new BoatLimit(vehicle, user);
    }

    public static boolean pitchOutOfRange(Rotation rotation) {
        return Math.abs(rotation.pitch()) > MAX_PITCH;
    }

    public boolean onlyByMouse() {
        return !positions.current().rotatedByTeleport()
                && !positions.previous().rotatedByTeleport()
                && !serverMayHaveRotated()
                && !newPlayerPending();
    }

    public boolean rotatedByMouse() {
        SentPosition current = positions.current();
        SentPosition previous = positions.previous();
        boolean teleported = current.teleported() || previous.teleported();
        if (!current.rotationSent() || teleported || !onlyByMouse()) {
            return false;
        }
        boolean yawRotated = current.yaw() != previous.yaw() && !vehicleMayHaveRotated();
        return yawRotated || current.pitch() != previous.pitch();
    }

    // Entity.rideTick sends the rotation ahead of AbstractBoat.positionRider, so the last one comes a tick later
    public boolean vehicleMayHaveRotated() {
        return vehicle.mayRotateRider() || mayHaveBeenRotatedByVehicle;
    }

    public double boatExcess(long tick) {
        SentPosition current = positions.current();
        if (!current.rotationSent() || current.teleported() || serverMayHaveRotated()) {
            return 0.0;
        }
        return boatLimit.excess(current.yaw(), tick);
    }

    public @Nullable Rotation differentUse(float vehicleRotation, boolean yawKnown) {
        SentPosition current = positions.current();
        if (serverMayHaveRotated()) {
            return null;
        }
        float yaw = current.yaw() - vehicleRotation;
        // AbstractBoat.clampRotation adds and subtracts in every tick, one in which the boat does not turn too
        boolean rounds = vehicleRotation != 0.0F || vehicle.mayRotateRider();
        float rounding = rounds ? ROUNDINGS * Degrees.rounding(Math.abs(yaw) + MAX_WRAP) : 0.0F;
        return uses.different(yaw, current.pitch(), yawKnown ? rounding : Float.MAX_VALUE);
    }

    public String details() {
        SentPosition current = positions.current();
        SentPosition previous = positions.previous();
        return String.format(
                Locale.ROOT,
                "yaw %+.3f, pitch %+.3f",
                current.yaw() - previous.yaw(),
                current.pitch() - previous.pitch());
    }

    public boolean unchanged(Rotation rotation) {
        return rotLastKnown && rotation.yaw() == yRotLast && rotation.pitch() == xRotLast;
    }

    public boolean serverMayHaveRotated() {
        return pendingRotations > 0 || serverRotatedThisTick;
    }

    void sent(Rotation rotation, TriState bySendPosition) {
        float yaw = rotation.yaw();
        float pitch = rotation.pitch();
        repeated = bySendPosition.isTrue() && unchanged(rotation);
        if (bySendPosition.isTrue()) {
            yRotLast = yaw;
            xRotLast = pitch;
            rotLastKnown = true;
        } else if (bySendPosition.isUnknown()) {
            rotLastKnown = unchanged(rotation);
            sentByNewPlayer = true;
        }
    }

    void repeatUnsent() {
        if (!positions.current().rotationSent() && vehicle.riding().isFalse()) {
            repeatLast();
        }
    }

    // LocalPlayer.sendPosition leaves out the rotation it sent last, which the accept of a teleport does not change
    public void repeatLast() {
        if (rotLastKnown && !newPlayerPending()) {
            positions.writing().unsentRotation(yRotLast, xRotLast);
        }
    }

    void used(Rotation rotation) {
        uses.used(rotation);
    }

    void accepted() {
        repeated = false;
    }

    boolean newPlayerPending() {
        return pendingPlayers > 0;
    }

    void newPlayerSent() {
        pendingPlayers++;
        rotLastKnown = false;
        sentByNewPlayer = false;
    }

    // a new LocalPlayer has 0 for both
    void newPlayerReceived() {
        pendingPlayers--;
        if (pendingPlayers == 0 && !sentByNewPlayer) {
            yRotLast = 0.0F;
            xRotLast = 0.0F;
            rotLastKnown = true;
        }
    }

    // a respawn that keeps yRotLast and xRotLast
    void respawnSent() {
        pendingPlayers++;
    }

    void respawnReceived() {
        pendingPlayers--;
    }

    void serverRotationSent() {
        pendingRotations++;
    }

    void serverRotationReceived() {
        pendingRotations--;
        serverRotatedThisTick = true;
    }

    void tickEnd() {
        serverRotatedThisTick = false;
        mayHaveBeenRotatedByVehicle = vehicle.mayRotateRider();
        uses.tickEnd();
    }
}
