/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.mouse;

import ac.rook.core.player.replica.movement.rotation.SentRotations;

// Entity.turn stops the pitch there, and a mouse that goes on rotates the player from there
final class PitchLimit {

    private static final float MAX_SWING = 45.0F; // a mouse may reach it and come back within the tick

    private PitchLimit() {}

    static boolean reached(float pitch) {
        return Math.abs(pitch) >= SentRotations.MAX_PITCH;
    }

    static boolean mayComeFrom(float previous, float current, MouseSensitivity sensitivity) {
        if (Math.max(Math.abs(previous), Math.abs(current)) < SentRotations.MAX_PITCH - MAX_SWING) {
            return false;
        }
        float limit = Math.copySign(SentRotations.MAX_PITCH, current);
        return current == limit
                || sensitivity.fits(previous, current).isFalse()
                        && !sensitivity.fits(limit, current).isFalse();
    }
}
