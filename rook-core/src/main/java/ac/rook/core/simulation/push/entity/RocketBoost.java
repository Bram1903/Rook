/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.entity;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.math.ViewVector;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.rotation.Sine;

public final class RocketBoost {

    private static final double LOOK_PUSH = 0.1; // FireworkRocketEntity.tick, while the target is fall flying
    private static final double LOOK_SPEED = 1.5; // FireworkRocketEntity.tick
    private static final double PULL = 0.5; // FireworkRocketEntity.tick

    private final ViewVector look;
    private final Area boosted = new Area();
    private final Area possible = new Area();

    public RocketBoost(Sine sine) {
        this.look = new ViewVector(sine);
    }

    public void widen(Tick tick, TriState fallFlying, Area velocity) {
        int min = fallFlying.isTrue() ? tick.flight().minRockets() : 0;
        int max = fallFlying.canBeTrue() ? tick.flight().maxRockets() : 0;
        if (max == 0) {
            return;
        }
        look.calculate(tick.current().pitch(), tick.current().yaw());
        boosted.set(velocity);
        possible.clear();
        for (int rockets = 0; rockets <= max; rockets++) {
            if (rockets >= min) {
                possible.include(boosted);
            }
            boost(boosted.x(), look.x());
            boost(boosted.y(), look.y());
            boost(boosted.z(), look.z());
        }
        velocity.set(possible);
    }

    public static void widenAnyLook(Tick tick, Area velocity) {
        int max = tick.flight().fallFlying().canBeTrue() ? tick.flight().maxRockets() : 0;
        for (int rocket = 0; rocket < max; rocket++) {
            includeAnyLook(velocity.x());
            includeAnyLook(velocity.y());
            includeAnyLook(velocity.z());
        }
    }

    private static void includeAnyLook(Span velocity) {
        double min = boosted(velocity.min(), -1.0);
        double max = boosted(velocity.max(), 1.0);
        velocity.include(min).include(max);
    }

    private static void boost(Span velocity, double look) {
        velocity.set(boosted(velocity.min(), look), boosted(velocity.max(), look));
    }

    private static double boosted(double velocity, double look) {
        return velocity + (look * LOOK_PUSH + (look * LOOK_SPEED - velocity) * PULL);
    }
}
