/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.position;

import ac.rook.core.player.replica.movement.teleport.Teleport;
import org.jspecify.annotations.Nullable;

// what the client sent by the end of one of its ticks. LocalPlayer.sendPosition sends a position that moved more than
// 0.0002 from the last one it sent, or one in every 20 ticks, a rotation that changed, and its two flags
public sealed interface SentPosition permits MutablePosition {

    double THRESHOLD = 2.0E-4; // LocalPlayer.sendPosition, a smaller move is not sent

    // the position sendPosition last sent, which the client is within 0.0002 of at the end of every tick it runs
    // sendPosition in, or where a teleport put it that near. handleMovePlayer leaves the last one sent as it was
    double x();

    double y();

    double z();

    float yaw();

    float pitch();

    boolean onGround();

    boolean horizontalCollision();

    boolean positionSent();

    boolean rotationSent();

    boolean teleported();

    boolean rotatedByTeleport();

    @Nullable
    Teleport teleport();

    boolean teleportMotionKnown();

    double teleportMotion();

    // whether the client may still stand where it accepted its last teleport: until sendPosition sends a position,
    // which LocalPlayer.tick runs only once the client has loaded the level and while it rides nothing
    boolean atAcceptedPosition();

    double acceptedX();

    double acceptedY();

    double acceptedZ();
}
