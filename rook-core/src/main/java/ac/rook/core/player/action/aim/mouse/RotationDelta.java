/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.mouse;

import ac.rook.core.player.action.aim.AimHistory;
import ac.rook.core.state.TriState;
import lombok.Getter;

@Getter
public final class RotationDelta {

    private float deltaYaw;
    private float deltaPitch;
    private boolean byMouse;
    // whether it is a whole number of times the GCD, as when only the mouse rotated the player. A silent aim that went
    // back leaves one behind, though its own rotations do not fit
    private TriState yawFits = TriState.UNKNOWN;
    private TriState pitchFits = TriState.UNKNOWN;
    private double yawFitsByChance;
    private double pitchFitsByChance;

    public void set(AimHistory<AimRotation> rotations, int fromTicksAgo, int toTicksAgo, MouseSensitivity sensitivity) {
        AimRotation from = rotations.get(fromTicksAgo);
        AimRotation to = rotations.get(toTicksAgo);
        deltaYaw = to.yaw() - from.yaw();
        deltaPitch = to.pitch() - from.pitch();
        yawFitsByChance = sensitivity.fitsByChance(from.yaw(), to.yaw());
        pitchFitsByChance = sensitivity.fitsByChance(from.pitch(), to.pitch());

        byMouse = true;
        boolean yawKnown = true;
        boolean pitchKnown = !PitchLimit.mayComeFrom(from.pitch(), to.pitch(), sensitivity);
        for (int ticksAgo = toTicksAgo; ticksAgo < fromTicksAgo; ticksAgo++) {
            AimRotation between = rotations.get(ticksAgo);
            byMouse &= between.byMouse();
            yawKnown &= between.yawKnown() && !between.mayBeScoping();
            pitchKnown &= !between.mayBeScoping() && !PitchLimit.reached(between.pitch());
        }
        yawFits = byMouse && yawKnown ? sensitivity.fits(from.yaw(), to.yaw()) : TriState.UNKNOWN;
        pitchFits = byMouse && pitchKnown ? sensitivity.fits(from.pitch(), to.pitch()) : TriState.UNKNOWN;
    }

    public double degrees() {
        return Math.hypot(deltaYaw, deltaPitch);
    }
}
