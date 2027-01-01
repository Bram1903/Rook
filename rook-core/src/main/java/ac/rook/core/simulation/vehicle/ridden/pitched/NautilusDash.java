/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.ridden.pitched;

import ac.rook.core.math.Area;
import ac.rook.core.math.Degrees;
import ac.rook.core.math.Span;
import ac.rook.core.math.ViewVector;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.BlockSpeedFactor;
import ac.rook.core.simulation.vehicle.DeltaRotation;
import ac.rook.core.simulation.vehicle.ridden.Dash;
import ac.rook.protocol.geometry.rotation.Sine;

public final class NautilusDash {

    private static final float MOMENTUM_IN_WATER = 1.2F; // AbstractNautilus.DASH_MOMENTUM_IN_WATER
    private static final float MOMENTUM_ON_LAND = 0.5F; // AbstractNautilus.DASH_MOMENTUM_ON_LAND

    private final PitchedInput pitchedInput;
    private final ViewVector riderLook;
    private final BlockSpeedFactor speedFactor = new BlockSpeedFactor();

    public NautilusDash(Sine sine, PitchedInput pitchedInput) {
        this.pitchedInput = pitchedInput;
        this.riderLook = new ViewVector(sine);
    }

    public void executeRidersJump(Tick tick, Branch branch) {
        float momentum = (branch.inWater() ? MOMENTUM_IN_WATER : MOMENTUM_ON_LAND)
                * tick.vehicle().ridden().jumpScale();
        Span speed = tick.vehicle().ridden().speedAttribute();
        double min = momentum * speed.min() * speedFactor.minBeforeMove(tick);
        double max = momentum * speed.max() * speedFactor.maxBeforeMove(tick);
        riderLook.calculate(pitchedInput.riderPitch(tick), riderYaw(tick));
        Area movement = branch.movement();
        Dash.along(movement.x(), riderLook.x(), min, max);
        Dash.along(movement.y(), riderLook.y(), min, max);
        Dash.along(movement.z(), riderLook.z(), min, max);
    }

    // an interpolation sends the yaw it goes to
    private static float riderYaw(Tick tick) {
        if (tick.vehicle().mayInterpolate()) {
            return tick.vehicle().ridden().riderYaw();
        }
        float previousYaw = tick.previous().yaw();
        return previousYaw + Degrees.wrap(tick.current().yaw() - previousYaw) / DeltaRotation.NAUTILUS;
    }

    public void maxJump(Tick tick, Area into) {
        double max = MOMENTUM_IN_WATER
                * tick.vehicle().ridden().jumpScale()
                * tick.vehicle().ridden().speedAttribute().max();
        into.x().add(-max, max);
        into.y().add(-max, max);
        into.z().add(-max, max);
    }
}
