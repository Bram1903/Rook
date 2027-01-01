/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig.progress;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.vehicle.Vehicle;
import org.jspecify.annotations.Nullable;

// where Entity.updateFluidOnEyes found the eye that the dig of the next tick reads
final class PreviousFeet {

    private static final int SEATS = 3; // Entity.rideTick reads the fluid before it moves the rider to its seat

    private final PossiblePosition feet = new PossiblePosition();
    private final PossiblePosition[] seats = new PossiblePosition[SEATS];
    private int ticksSeated;
    private int ticksOnFoot;

    PreviousFeet() {
        for (int index = 0; index < SEATS; index++) {
            seats[index] = new PossiblePosition();
        }
    }

    void tickEnd(Positions positions, Vehicle vehicle, long tick) {
        ticksOnFoot = vehicle.riding().isFalse() ? ticksOnFoot + 1 : 0;
        PossiblePosition seat = vehicle.riding().isTrue() ? vehicle.seat(tick + 1) : null;
        if (seat == null) {
            ticksSeated = 0;
            feet.set(positions.startX(), positions.startY(), positions.startZ());
            return;
        }
        seats[ticksSeated % SEATS].set(seat);
        ticksSeated++;
        feet.set(seat);
        for (int index = 0; index < SEATS; index++) {
            feet.include(seats[index]);
        }
    }

    @Nullable
    PossiblePosition possible() {
        return ticksOnFoot > 1 || ticksSeated >= SEATS ? feet : null;
    }
}
