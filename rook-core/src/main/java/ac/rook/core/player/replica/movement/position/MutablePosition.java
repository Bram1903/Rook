/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.position;

import ac.rook.core.player.replica.movement.teleport.Teleport;
import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

@Getter
public final class MutablePosition implements SentPosition {

    private double x;
    private double y;
    private double z;
    private double lastSentX; // LocalPlayer.xLast, which no teleport moves
    private double lastSentY;
    private double lastSentZ;
    private float yaw;
    private float pitch;
    private boolean onGround;
    private boolean horizontalCollision;
    private boolean positionSent;
    private boolean rotationSent;
    private @Nullable Teleport teleport;
    private int teleportsAccepted;
    private boolean rotatedByTeleport;
    private double teleportMotion;
    private boolean teleportMotionKnown;
    private boolean atAcceptedPosition;
    private double acceptedX;
    private double acceptedY;
    private double acceptedZ;

    public void position(double x, double y, double z) {
        this.x = WorldLimit.horizontal(x);
        this.y = WorldLimit.vertical(y);
        this.z = WorldLimit.horizontal(z);
        lastSentX = this.x;
        lastSentY = this.y;
        lastSentZ = this.z;
        positionSent = true;
        atAcceptedPosition = false;
    }

    // LocalPlayer.sendPosition
    public void clearAccepted() {
        atAcceptedPosition = false;
    }

    public void stayAtAccepted() {
        atAcceptedPosition = true;
    }

    public void rotation(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = pitch;
        rotationSent = true;
    }

    public void unsentRotation(float yaw, float pitch) {
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public void flags(boolean onGround, boolean horizontalCollision) {
        this.onGround = onGround;
        this.horizontalCollision = horizontalCollision;
    }

    public void offGround() {
        onGround = false;
    }

    public void accept(Teleport teleport, double x, double y, double z, float yaw, float pitch) {
        acceptedPosition(Vector3d.of(x, y, z));
        atAcceptedPosition = true;
        Teleport both = this.teleport == null ? teleport : teleport.withMotionOf(this.teleport);
        teleportMotionKnown = both != null && (this.teleport == null || teleportMotionKnown || both == teleport);
        this.teleport = both == null ? teleport : both;
        teleportsAccepted++;
        Vector3d motion = teleport.motion();
        teleportMotion += Math.max(Math.abs(motion.x()), Math.max(Math.abs(motion.y()), Math.abs(motion.z())));
        this.yaw = yaw;
        this.pitch = pitch;
        rotatedByTeleport |= teleport.rotates();
    }

    void acceptedPosition(Vector3d position) {
        acceptedX = WorldLimit.horizontal(position.x());
        acceptedY = WorldLimit.vertical(position.y());
        acceptedZ = WorldLimit.horizontal(position.z());
        // LocalPlayer.sendPosition may send nothing this near to the last one
        if (!movedEnough(acceptedX, acceptedY, acceptedZ)) {
            stayAt(acceptedX, acceptedY, acceptedZ);
        }
    }

    // where the client is, which is not where it sent last
    void stayAt(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    boolean movedEnough(double toX, double toY, double toZ) {
        double movedX = toX - lastSentX;
        double movedY = toY - lastSentY;
        double movedZ = toZ - lastSentZ;
        return movedX * movedX + movedY * movedY + movedZ * movedZ > THRESHOLD * THRESHOLD;
    }

    // a new LocalPlayer stands at the origin, where Entity's constructor puts it, and has sent nothing
    public void newPlayer(float yaw) {
        x = 0.0;
        y = 0.0;
        z = 0.0;
        lastSentX = 0.0;
        lastSentY = 0.0;
        lastSentZ = 0.0;
        this.yaw = yaw;
        pitch = 0.0F;
        onGround = false;
        horizontalCollision = false;
        positionSent = false;
        rotationSent = false;
        teleport = null;
        teleportsAccepted = 0;
        rotatedByTeleport = false;
        teleportMotion = 0.0;
        atAcceptedPosition = false;
    }

    public void continueFrom(MutablePosition last) {
        x = last.x;
        y = last.y;
        z = last.z;
        lastSentX = last.lastSentX;
        lastSentY = last.lastSentY;
        lastSentZ = last.lastSentZ;
        yaw = last.yaw;
        pitch = last.pitch;
        onGround = last.onGround;
        horizontalCollision = last.horizontalCollision;
        atAcceptedPosition = last.atAcceptedPosition;
        acceptedX = last.acceptedX;
        acceptedY = last.acceptedY;
        acceptedZ = last.acceptedZ;
        positionSent = false;
        rotationSent = false;
        teleport = null;
        teleportsAccepted = 0;
        rotatedByTeleport = false;
        teleportMotion = 0.0;
    }

    @Override
    public boolean rotatedByTeleport() {
        return rotatedByTeleport;
    }

    @Override
    public boolean teleported() {
        return teleportsAccepted > 0;
    }
}
