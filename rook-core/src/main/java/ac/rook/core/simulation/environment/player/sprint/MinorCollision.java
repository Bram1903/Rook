/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.sprint;

import ac.rook.core.math.Degrees;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.player.PossibleInputs;
import ac.rook.protocol.world.entity.player.input.Input;

// LocalPlayer.isHorizontalCollisionMinor
public final class MinorCollision {

    private static final double MINOR_ANGLE = 0.13962634F; // LocalPlayer.MINOR_COLLISION_ANGLE_THRESHOLD_RADIAN
    private static final double MIN_MOVE = Math.sqrt(1.0E-5F); // LocalPlayer.isHorizontalCollisionMinor
    private static final double MOVE_ERROR = 2 * SentPosition.THRESHOLD; // LocalPlayer.sendPosition, at both ends
    private static final double SINE_ERROR = 1.0E-3; // Mth.sin

    private boolean walked;
    private boolean collided;

    public void applyTo(Tick tick) {
        boolean walks = walks(tick);
        boolean horizontalCollision = collided || tick.previous().horizontalCollision();
        tick.sprint().stoppedByWall(walked && walks && horizontalCollision && !mayBeMinor(tick));
        walked = walks;
        collided = false;
    }

    public void tickSimulated(SimulationResult result) {
        collided = result.everyFit(branch -> branch.stoppedSideways().isTrue());
    }

    // Entity.move, horizontalCollision of the last one
    private static boolean walks(Tick tick) {
        return !tick.mover().vehicle()
                && !tick.spawn().newPlayer()
                && !tick.teleports().teleported()
                && !tick.vehicle().dismounted()
                && !tick.collision().pushedBySlime()
                && tick.collision().pushed().isZero()
                && tick.collision().putBack().isZero()
                && tick.spin().launch().isFalse()
                && tick.vehicle().passenger().isFalse()
                && tick.spectator().isFalse()
                && tick.otherCamera().isFalse();
    }

    private static boolean mayBeMinor(Tick tick) {
        double moved = Math.hypot(tick.previousMovedX(), tick.previousMovedZ());
        if (moved + MOVE_ERROR < MIN_MOVE) {
            return false;
        }
        double maxAngle = MINOR_ANGLE + SINE_ERROR + MOVE_ERROR / moved;
        PossibleInputs keys = tick.previousKeys();
        for (int index = 0; index < keys.possibleCount(); index++) {
            if (keyAngle(tick, keys.possible(index)) < maxAngle) {
                return true;
            }
        }
        return false;
    }

    private static double keyAngle(Tick tick, Input keys) {
        int left = impulse(keys.left(), keys.right());
        int forward = impulse(keys.forward(), keys.backward());
        if (left == 0 && forward == 0) {
            return Math.PI;
        }
        float yaw = Degrees.toRadians(tick.previous().yaw());
        double wantedX = left * Math.cos(yaw) - forward * Math.sin(yaw);
        double wantedZ = forward * Math.cos(yaw) + left * Math.sin(yaw);
        double across = wantedX * tick.previousMovedZ() - wantedZ * tick.previousMovedX();
        double along = wantedX * tick.previousMovedX() + wantedZ * tick.previousMovedZ();
        return Math.abs(Math.atan2(across, along));
    }

    private static int impulse(boolean positive, boolean negative) {
        return (positive ? 1 : 0) - (negative ? 1 : 0);
    }
}
