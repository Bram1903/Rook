/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.inside.InsideBlocks;

public final class StuckSpeed {

    private static final double WEB_SIDEWAYS = 0.25; // WebBlock.entityInside
    private static final double WEB_VERTICAL = 0.05F; // WebBlock.entityInside
    private static final double WOVEN_WEB_SIDEWAYS = 0.5; // WebBlock.entityInside, with MobEffects.WEAVING
    private static final double WOVEN_WEB_VERTICAL = 0.25; // WebBlock.entityInside, with MobEffects.WEAVING
    private static final double BUSH_SIDEWAYS = 0.8F; // SweetBerryBushBlock.entityInside
    private static final double BUSH_VERTICAL = 0.75; // SweetBerryBushBlock.entityInside
    private static final double POWDER_SNOW_SIDEWAYS = 0.9F; // PowderSnowBlock.entityInside
    private static final double POWDER_SNOW_VERTICAL = 1.5; // PowderSnowBlock.entityInside

    private final Span sideways = new Span();
    private final Span vertical = new Span();

    public Area apply(Tick tick, Area movement, Area into) {
        InsideBlocks passed = tick.collision().previousInside();
        sideways.clear();
        vertical.clear();
        if (passed.cobweb().canBeTrue() && tick.effects().wasWeaving().canBeFalse()) {
            include(WEB_SIDEWAYS, WEB_VERTICAL);
        }
        if (passed.cobweb().canBeTrue() && tick.effects().wasWeaving().canBeTrue()) {
            include(WOVEN_WEB_SIDEWAYS, WOVEN_WEB_VERTICAL);
        }
        boolean living = tick.mover().living();
        if (living && passed.sweetBerryBush().canBeTrue()) {
            include(BUSH_SIDEWAYS, BUSH_VERTICAL);
        }
        TriState powderSnow = living ? passed.powderSnowAtFeet() : passed.powderSnow();
        if (powderSnow.canBeTrue()) {
            include(POWDER_SNOW_SIDEWAYS, POWDER_SNOW_VERTICAL);
        }
        into.set(movement);
        into.x().multiply(sideways.min(), sideways.max());
        into.y().multiply(vertical.min(), vertical.max());
        into.z().multiply(sideways.min(), sideways.max());
        return into;
    }

    private void include(double sidewaysSpeed, double verticalSpeed) {
        sideways.include(sidewaysSpeed);
        vertical.include(verticalSpeed);
    }
}
