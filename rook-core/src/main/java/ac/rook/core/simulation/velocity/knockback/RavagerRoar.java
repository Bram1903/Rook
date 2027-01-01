/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.knockback;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.position.Location;

// Ravager.strongKnockback
public final class RavagerRoar {

    private static final double SIDEWAYS = 4.0;
    private static final double UPWARD = 0.2;
    private static final double MIN_DISTANCE_SQUARED = 0.001;

    private final Span awayX = new Span();
    private final Span awayZ = new Span();

    public void push(Area ravager, Location player, Area velocity) {
        awayX.set(player.x() - ravager.x().max(), player.x() - ravager.x().min());
        awayZ.set(player.z() - ravager.z().max(), player.z() - ravager.z().min());
        double nearestX = awayX.distanceTo(0.0);
        double nearestZ = awayZ.distanceTo(0.0);
        double max = SIDEWAYS / Math.sqrt(Math.max(nearestX * nearestX + nearestZ * nearestZ, MIN_DISTANCE_SQUARED));
        push(awayX, max, velocity.x());
        velocity.y().add(0.0, UPWARD);
        push(awayZ, max, velocity.z());
    }

    private static void push(Span away, double max, Span velocity) {
        velocity.add(away.min() < 0.0 ? -max : 0.0, away.max() > 0.0 ? max : 0.0);
    }
}
