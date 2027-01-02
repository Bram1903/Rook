/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.ridden;

import ac.rook.core.math.Area;
import ac.rook.core.math.Normal;
import ac.rook.core.math.Span;
import ac.rook.core.math.ViewVector;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.input.vertical.Jump;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.travel.BlockSpeedFactor;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.rotation.Sine;

public final class RiddenCamel {

    private static final float DASH_HORIZONTAL_MOMENTUM = 22.2222F; // Camel.DASH_HORIZONTAL_MOMENTUM
    public static final float DASH_VERTICAL_MOMENTUM = 1.4285F; // Camel.DASH_VERTICAL_MOMENTUM

    private final RiddenHorse horse;
    private final ViewVector look;
    private final BlockSpeedFactor speedFactor = new BlockSpeedFactor();

    public RiddenCamel(RiddenHorse horse, Sine sine) {
        this.horse = horse;
        this.look = new ViewVector(sine);
    }

    public void ride(Tick tick, Branch branch) {
        TriState standsStill = tick.vehicle().ridden().ignoresInput();
        horse.riddenInput(branch, standsStill);
        if (branch.jumps()) {
            executeRidersJump(tick, branch);
        }
        if (branch.onGround()) {
            stayInPlace(standsStill, branch.movement());
        }
    }

    private void executeRidersJump(Tick tick, Branch branch) {
        float scale = tick.vehicle().ridden().jumpScale();
        Span speed = tick.vehicle().ridden().speedAttribute();
        look.calculate(tick.current().pitch(), tick.current().yaw());
        double horizontal = Math.sqrt(look.x() * look.x() + look.z() * look.z());
        double min = DASH_HORIZONTAL_MOMENTUM * scale * speed.min() * speedFactor.minBeforeMove(tick);
        double max = DASH_HORIZONTAL_MOMENTUM * scale * speed.max() * speedFactor.maxBeforeMove(tick);
        Area movement = branch.movement();
        Dash.along(movement.x(), Normal.of(look.x(), horizontal), min, max);
        Dash.along(movement.z(), Normal.of(look.z(), horizontal), min, max);
        double minUp = DASH_VERTICAL_MOMENTUM * scale * (double) Jump.minPower(tick, 1.0F);
        double maxUp = DASH_VERTICAL_MOMENTUM * scale * (double) Jump.maxPower(tick, 1.0F);
        movement.y().add(minUp, maxUp);
    }

    private static void stayInPlace(TriState standsStill, Area movement) {
        if (standsStill.isTrue()) {
            movement.x().set(0.0);
            movement.z().set(0.0);
        } else if (standsStill.isUnknown()) {
            movement.x().include(0.0);
            movement.z().include(0.0);
        }
    }

    public void maxJump(Tick tick, Area into) {
        float scale = tick.vehicle().ridden().jumpScale();
        double forward = DASH_HORIZONTAL_MOMENTUM
                * scale
                * tick.vehicle().ridden().speedAttribute().max();
        into.x().add(-forward, forward);
        into.y().add(0.0, DASH_VERTICAL_MOMENTUM * scale * (double) Jump.maxPower(tick, 1.0F));
        into.z().add(-forward, forward);
    }
}
