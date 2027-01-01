/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.player.input.Input;

public final class Ticks {

    public static final double SPRINT_STEP = 0.98 * 0.13; // LivingEntity.travel: forward 0.98 at 0.1 * 1.3 on 0.6
    public static final double JUMP = 0.42; // Attributes.JUMP_STRENGTH
    public static final double FALL_FROM_REST = 0.0784; // (0 - 0.08) * 0.98, LivingEntity.travelInAir
    public static final double NO_POSITION_ROOM = 2.0E-4; // LocalPlayer.sendPosition
    public static final double Y = 64.0;

    private Ticks() {}

    public static Tick standing() {
        Tick tick = new Tick();
        tick.previous().position(0.0, Y, 0.0);
        tick.current().position(0.0, Y, 0.0);
        return tick;
    }

    public static Tick sprint(double step) {
        Tick tick = from(standing(), Input.EMPTY.withForward(true));
        tick.current().position(0.0, Y, step);
        tick.sprint().sprinting(TriState.TRUE).modifier(TriState.TRUE);
        return tick;
    }

    public static Tick from(Tick tick, Input keys) {
        tick.keys().clear().add(keys);
        return tick;
    }

    public static Tick movedBy(double x, double y, double z) {
        Tick tick = standing();
        tick.current().position(x, Y + y, z).onGround(false);
        return tick;
    }

    public static Tick thrown(Tick tick, Knockback.Kind kind, double x, double y, double z, TriState applied) {
        tick.knockbacks().clear().add().set(1, kind, applied).motion().set(x, y, z);
        return tick;
    }
}
