/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.mouse;

import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.state.TriState;
import lombok.Getter;

// how the player rotated in one of the client's ticks, zero where the mouse lay still
@Getter
public final class AimRotation {

    private static final float MEASURED_PITCH = 75.0F; // a swing from here to the limit is too rare to measure wrong

    private float yaw;
    private float pitch;
    private float deltaYaw;
    private float deltaPitch;
    private boolean byMouse; // certainly, so not by a teleport or the server
    private boolean yawKnown; // not on a boat or a minecart, which rotate their rider
    private boolean mayBeScoping; // a spyglass makes the GCD eight times smaller
    // whether the delta is a whole number of times the GCD. False too for a few ticks after the smooth camera or
    // another sensitivity starts
    private TriState yawFits = TriState.UNKNOWN;
    private TriState pitchFits = TriState.UNKNOWN;

    public void set(
            SentPosition previous,
            SentPosition current,
            boolean byMouse,
            boolean yawKnown,
            boolean mayBeScoping,
            MouseSensitivity sensitivity) {
        this.yaw = current.yaw();
        this.pitch = current.pitch();
        this.deltaYaw = yaw - previous.yaw();
        this.deltaPitch = pitch - previous.pitch();
        this.byMouse = byMouse;
        this.yawKnown = yawKnown;
        this.mayBeScoping = mayBeScoping;
        this.yawFits = byMouse && yawKnown ? update(previous.yaw(), current.yaw(), sensitivity) : TriState.UNKNOWN;
        this.pitchFits = byMouse ? updatePitch(previous.pitch(), current.pitch(), sensitivity) : TriState.UNKNOWN;
    }

    private TriState update(float previous, float current, MouseSensitivity sensitivity) {
        if (mayBeScoping) {
            return TriState.UNKNOWN;
        }
        TriState fits = sensitivity.fits(previous, current);
        sensitivity.rotated(previous, current);
        return fits;
    }

    private TriState updatePitch(float previous, float current, MouseSensitivity sensitivity) {
        boolean nearLimit = Math.max(Math.abs(previous), Math.abs(current)) >= MEASURED_PITCH;
        if (PitchLimit.mayComeFrom(previous, current, sensitivity) || nearLimit && !sensitivity.followed()) {
            return TriState.UNKNOWN;
        }
        return update(previous, current, sensitivity);
    }
}
