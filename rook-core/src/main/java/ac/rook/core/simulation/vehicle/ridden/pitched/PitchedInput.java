/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.ridden.pitched;

import ac.rook.core.math.Degrees;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.DeltaRotation;
import ac.rook.protocol.geometry.rotation.Sine;

public final class PitchedInput {

    private static final float BACKWARD = -0.5F; // HappyGhast.getRiddenInput, AbstractNautilus.getRiddenInput

    private final Sine sine;

    public PitchedInput(Sine sine) {
        this.sine = sine;
    }

    public void apply(Tick tick, Branch branch, float upward) {
        float zza = branch.maxZza();
        float forward = 0.0F;
        float up = 0.0F;
        if (zza != 0.0F) {
            float riderPitch = Degrees.toRadians(riderPitch(tick));
            forward = sine.cos(riderPitch);
            up = -sine.sin(riderPitch);
            if (zza < 0.0F) {
                forward *= BACKWARD;
                up *= BACKWARD;
            }
        }
        branch.input(branch.minXxa(), forward, branch.maxXxa(), forward);
        branch.yya(up + upward);
    }

    public float riderPitch(Tick tick) {
        // an interpolation sends the pitch it goes to
        return tick.vehicle().mayInterpolate()
                ? tick.vehicle().ridden().riderPitch()
                : tick.current().pitch() / DeltaRotation.RIDER_PITCH;
    }
}
