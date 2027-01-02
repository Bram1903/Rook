/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.input.vertical;

import ac.rook.core.math.Area;
import ac.rook.core.math.Degrees;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.collision.StuckSpeed;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.protocol.geometry.rotation.Sine;

public final class RiptideLaunch {

    public static final float HOP = 1.1999999F; // TridentItem.releaseUsing, a move up when on the ground

    private final Sine sine;
    private final StuckSpeed stuckSpeed = new StuckSpeed();
    private final Area hop = new Area();

    public RiptideLaunch(Sine sine) {
        this.sine = sine;
    }

    public void apply(Tick tick, Branch branch) {
        if (!branch.launches()) {
            return;
        }
        float yaw = Degrees.toRadians(tick.current().yaw());
        float pitch = Degrees.toRadians(tick.current().pitch());
        float x = -sine.sin(yaw) * sine.cos(pitch);
        float y = -sine.sin(pitch);
        float z = sine.cos(yaw) * sine.cos(pitch);
        float length = (float) Math.sqrt(x * x + y * y + z * z);
        Span strength = tick.spin().strength();
        push(branch.movement().x(), x, length, strength);
        push(branch.movement().y(), y, length, strength);
        push(branch.movement().z(), z, length, strength);
        if (tick.previous().onGround()) {
            hop.set(0.0, HOP, 0.0);
            if (branch.stuck()) {
                stuckSpeed.apply(tick, hop, hop);
                branch.free();
            }
            branch.lift().set(0.0, hop.y().max());
            // Entity.move: a hop against a ceiling takes the vertical speed of the launch
            if (tick.collision().hopCeiling().canBeTrue()) {
                branch.movement().y().include(0.0);
            }
        }
    }

    private static void push(Span velocity, float direction, float length, Span strength) {
        if (length == 0.0F) {
            return; // Entity.push leaves out what is not finite
        }
        float first = direction * ((float) strength.min() / length);
        float second = direction * ((float) strength.max() / length);
        velocity.add(Math.min(first, second), Math.max(first, second));
    }
}
