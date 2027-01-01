/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position.ridden;

import ac.rook.core.player.replica.vehicle.mount.HeldRod;
import org.jspecify.annotations.Nullable;

final class RodInterpolation {

    private static final long UNTIL_RECEIVED = Long.MAX_VALUE;

    private final int interpolationTicks;
    private @Nullable HeldRod rod;
    private long arrivedAt;

    RodInterpolation(int interpolationTicks) {
        this.interpolationTicks = interpolationTicks;
    }

    void mayArrive(HeldRod rod, long tick) {
        boolean ignoredBefore = this.rod == null || isOver(tick) || this.rod.kept();
        rod.mayArrive(ignoredBefore);
        this.rod = rod;
        arrivedAt = UNTIL_RECEIVED;
    }

    void arrived(HeldRod rod, long tick) {
        rod.arrived();
        if (rod == this.rod) {
            arrivedAt = tick;
        }
    }

    boolean certainlyStands(long tick) {
        return rod == null || isOver(tick) || tick - 1 > arrivedAt && rod.kept();
    }

    boolean arrivedBefore(long tick) {
        return rod == null || arrivedAt < tick;
    }

    private boolean isOver(long tick) {
        return tick - interpolationTicks + 1 >= arrivedAt;
    }
}
