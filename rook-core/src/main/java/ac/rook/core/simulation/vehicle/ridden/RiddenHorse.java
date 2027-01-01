/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.ridden;

import ac.rook.core.math.Area;
import ac.rook.core.math.Degrees;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.input.vertical.Jump;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.rotation.Sine;

final class RiddenHorse {

    private static final float SIDEWAYS = 0.5F; // AbstractHorse.getRiddenInput
    private static final float BACKWARD = 0.25F; // AbstractHorse.getRiddenInput
    private static final float JUMP_FORWARD = 0.4F; // AbstractHorse.executeRidersJump

    private final Sine sine;

    public RiddenHorse(Sine sine) {
        this.sine = sine;
    }

    public void ride(Tick tick, Branch branch) {
        boolean mayRear = branch.onGround() && !branch.jumps();
        riddenInput(branch, mayRear ? tick.vehicle().ridden().ignoresInput() : TriState.FALSE);
        if (branch.jumps()) {
            executeRidersJump(tick, branch);
        }
    }

    public void riddenInput(Branch branch, TriState ignored) {
        if (ignored.isTrue()) {
            branch.input(0.0F, 0.0F, 0.0F, 0.0F);
            return;
        }
        float maxXxa = branch.maxXxa() * SIDEWAYS;
        float maxZza = forward(branch.maxZza());
        if (ignored.isUnknown()) {
            branch.input(0.0F, 0.0F, maxXxa, maxZza);
            return;
        }
        branch.input(branch.minXxa() * SIDEWAYS, forward(branch.minZza()), maxXxa, maxZza);
    }

    private static float forward(float zza) {
        return zza <= 0.0F ? zza * BACKWARD : zza;
    }

    private void executeRidersJump(Tick tick, Branch branch) {
        float scale = tick.vehicle().ridden().jumpScale();
        Area movement = branch.movement();
        movement.y().set(Jump.minPower(tick, scale), Jump.maxPower(tick, scale));
        if (branch.maxZza() <= 0.0F) {
            return;
        }
        float yaw = Degrees.toRadians(tick.current().yaw());
        double x = -JUMP_FORWARD * sine.sin(yaw) * scale;
        double z = JUMP_FORWARD * sine.cos(yaw) * scale;
        movement.x().add(x, x);
        movement.z().add(z, z);
    }

    public void maxJump(Tick tick, Area into) {
        float scale = tick.vehicle().ridden().jumpScale();
        double forward = JUMP_FORWARD * scale;
        into.x().add(-forward, forward);
        into.y().include(Jump.maxPower(tick, scale));
        into.z().add(-forward, forward);
    }
}
