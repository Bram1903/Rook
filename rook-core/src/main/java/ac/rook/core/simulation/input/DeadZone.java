/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.input;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class DeadZone {

    private static final double MIN_MOTION = 0.003; // LivingEntity.aiStep
    private static final double MIN_HORIZONTAL_SQUARED = 9.0E-6; // LivingEntity.aiStep, a player's from 1.21.5

    private final boolean horizontalTogether;

    private DeadZone(boolean horizontalTogether) {
        this.horizontalTogether = horizontalTogether;
    }

    public static DeadZone ofPlayer(Protocol protocol) {
        return new DeadZone(protocol.isAtLeast(Release.V1_21_5));
    }

    public static DeadZone ofMob() {
        return new DeadZone(false);
    }

    public void apply(Area movement) {
        zero(movement.y());
        if (horizontalTogether) {
            zeroTogether(movement.x(), movement.z());
        } else {
            zero(movement.x());
            zero(movement.z());
        }
    }

    private static void zero(Span axis) {
        axis.set(zeroed(axis.min()), zeroed(axis.max()));
    }

    private static double zeroed(double velocity) {
        return Math.abs(velocity) < MIN_MOTION ? 0.0 : velocity;
    }

    private static void zeroTogether(Span x, Span z) {
        double maxX = Math.max(Math.abs(x.min()), Math.abs(x.max()));
        double maxZ = Math.max(Math.abs(z.min()), Math.abs(z.max()));
        if (maxX * maxX + maxZ * maxZ < MIN_HORIZONTAL_SQUARED) {
            x.set(0.0);
            z.set(0.0);
            return;
        }
        double minX = x.distanceTo(0.0);
        double minZ = z.distanceTo(0.0);
        if (minX * minX + minZ * minZ < MIN_HORIZONTAL_SQUARED) {
            x.include(0.0);
            z.include(0.0);
        }
    }
}
