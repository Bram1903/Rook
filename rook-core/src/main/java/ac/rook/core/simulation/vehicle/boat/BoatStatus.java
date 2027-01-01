/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.vehicle.boat;

import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.vehicle.TickBoat;
import ac.rook.core.state.TriState;
import lombok.AccessLevel;
import lombok.Getter;

final class BoatStatus {

    private static final float DECAY_IN_WATER = 0.9F; // AbstractBoat.floatBoat, IN_WATER and UNDER_FLOWING_WATER
    private static final float DECAY_UNDER_WATER = 0.45F; // AbstractBoat.floatBoat, UNDER_WATER
    private static final float DECAY_IN_AIR = 0.9F; // AbstractBoat.floatBoat, IN_AIR

    @Getter(AccessLevel.PACKAGE)
    private final Span decay = new Span();

    @Getter(AccessLevel.PACKAGE)
    private final Span depth = new Span();

    @Getter(AccessLevel.PACKAGE)
    private boolean mayBeUnderWater;

    @Getter(AccessLevel.PACKAGE)
    private boolean mayBeUnderFlow;

    @Getter(AccessLevel.PACKAGE)
    private boolean mayFloat;

    private boolean mayBeOnLand;
    private boolean mayBeInAir;

    @Getter(AccessLevel.PACKAGE)
    private boolean mayLandInWater;

    void update(Tick tick) {
        TickBoat boat = tick.vehicle().boat();
        TriState under = boat.underWater();
        TriState inWater = boat.inWater();
        TriState onLand = boat.onLand();
        mayBeUnderWater = under.canBeTrue() && boat.underFlowingWater().canBeFalse();
        mayBeUnderFlow = boat.underFlowingWater().canBeTrue();
        mayFloat = inWater.canBeTrue() && !under.isTrue();
        mayBeOnLand = inWater.canBeFalse() && onLand.canBeTrue();
        mayBeInAir = inWater.canBeFalse() && onLand.canBeFalse();
        mayLandInWater = inWater.canBeTrue() && boat.wasInAir().canBeTrue();
        updateDecay(boat.landFriction());
        updateDepth(boat.waterLevel(), tick.previous().y());
    }

    private void updateDecay(Span landFriction) {
        decay.clear();
        if (mayBeUnderWater) {
            decay.include(DECAY_UNDER_WATER);
        }
        if (mayBeUnderFlow || mayFloat) {
            decay.include(DECAY_IN_WATER);
        }
        if (mayBeInAir) {
            decay.include(DECAY_IN_AIR);
        }
        if (mayBeOnLand) {
            decay.include(landFriction);
        }
    }

    private void updateDepth(Span waterLevel, double feet) {
        depth.set(Math.max(waterLevel.min() - feet, 0.0), Math.max(waterLevel.max() - feet, 0.0));
    }

    boolean mayBeOutOfWater() {
        return mayBeOnLand || mayBeInAir;
    }
}
