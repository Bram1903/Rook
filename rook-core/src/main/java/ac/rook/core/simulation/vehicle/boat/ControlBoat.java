/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.boat;

import ac.rook.core.math.Area;
import ac.rook.core.math.Degrees;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.world.entity.player.input.Input;

final class ControlBoat {

    static final float FORWARD = 0.04F; // AbstractBoat.controlBoat
    private static final float SIDE_KEY = 0.005F; // AbstractBoat.controlBoat, one side key alone
    private static final float BACKWARD = 0.005F; // AbstractBoat.controlBoat

    private final Sine sine;

    ControlBoat(Sine sine) {
        this.sine = sine;
    }

    void apply(Tick tick, Branch branch) {
        float acceleration = acceleration(branch.keys());
        float yaw = tick.current().yaw();
        double x = sine.sin(Degrees.toRadians(-yaw)) * acceleration;
        double z = sine.cos(Degrees.toRadians(yaw)) * acceleration;
        Area movement = branch.movement();
        movement.x().add(x, x);
        movement.z().add(z, z);
    }

    private static float acceleration(Input keys) {
        float acceleration = 0.0F;
        if (keys.right() != keys.left() && !keys.forward() && !keys.backward()) {
            acceleration += SIDE_KEY;
        }
        if (keys.forward()) {
            acceleration += FORWARD;
        }
        if (keys.backward()) {
            acceleration -= BACKWARD;
        }
        return acceleration;
    }
}
