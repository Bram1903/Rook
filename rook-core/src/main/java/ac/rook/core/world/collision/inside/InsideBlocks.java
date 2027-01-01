/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.inside;

import ac.rook.core.state.TriState;
import lombok.Getter;

@Getter
public final class InsideBlocks {

    private TriState cobweb = TriState.FALSE;
    private TriState sweetBerryBush = TriState.FALSE;
    private TriState powderSnow = TriState.FALSE;
    private TriState powderSnowAtFeet = TriState.FALSE;
    private TriState honey = TriState.FALSE;
    private TriState fallReset = TriState.FALSE;
    private TriState water = TriState.FALSE;

    public TriState stuck() {
        return cobweb.or(sweetBerryBush).or(powderSnowAtFeet);
    }

    public TriState stuckNonLiving() {
        return cobweb.or(powderSnow);
    }

    public void set(InsideBlocks other) {
        cobweb = other.cobweb;
        sweetBerryBush = other.sweetBerryBush;
        powderSnow = other.powderSnow;
        powderSnowAtFeet = other.powderSnowAtFeet;
        honey = other.honey;
        fallReset = other.fallReset;
        water = other.water;
    }

    // Entity.stuckSpeedMultiplier stays until the next Entity.move, which a vehicle makes only while it is ridden
    public void mayStillHold(InsideBlocks before) {
        cobweb = cobweb.or(before.cobweb.and(TriState.UNKNOWN));
        sweetBerryBush = sweetBerryBush.or(before.sweetBerryBush.and(TriState.UNKNOWN));
        powderSnowAtFeet = powderSnowAtFeet.or(before.powderSnowAtFeet.and(TriState.UNKNOWN));
        powderSnow = powderSnow.or(before.powderSnow.and(TriState.UNKNOWN));
    }

    public void include(InsideBlocks other) {
        cobweb = cobweb.or(other.cobweb);
        sweetBerryBush = sweetBerryBush.or(other.sweetBerryBush);
        powderSnow = powderSnow.or(other.powderSnow);
        powderSnowAtFeet = powderSnowAtFeet.or(other.powderSnowAtFeet);
        honey = honey.or(other.honey);
        fallReset = fallReset.or(other.fallReset);
        water = water.or(other.water);
    }

    public void clear() {
        cobweb = TriState.FALSE;
        sweetBerryBush = TriState.FALSE;
        powderSnow = TriState.FALSE;
        powderSnowAtFeet = TriState.FALSE;
        honey = TriState.FALSE;
        fallReset = TriState.FALSE;
        water = TriState.FALSE;
    }

    public void playerDead(TriState dead) {
        cobweb = cobweb.and(dead.not());
        sweetBerryBush = sweetBerryBush.and(dead.not());
        powderSnow = powderSnow.and(dead.not());
        powderSnowAtFeet = powderSnowAtFeet.and(dead.not());
        honey = honey.and(dead.not());
        fallReset = fallReset.and(dead.not());
        water = water.and(dead.not());
    }

    void passed(Kind kind, boolean certainly) {
        TriState passed = certainly ? TriState.TRUE : TriState.UNKNOWN;
        switch (kind) {
            case COBWEB -> cobweb = cobweb.or(passed);
            case SWEET_BERRY_BUSH -> sweetBerryBush = sweetBerryBush.or(passed);
            case POWDER_SNOW -> powderSnow = powderSnow.or(passed);
            case HONEY -> honey = honey.or(passed);
        }
    }

    void powderSnowAtFeet(TriState atFeet) {
        powderSnowAtFeet = atFeet;
    }

    void fallReset(TriState reset) {
        fallReset = reset;
    }

    public void water(TriState passed) {
        water = passed;
    }

    enum Kind {
        COBWEB,
        SWEET_BERRY_BUSH,
        POWDER_SNOW,
        HONEY
    }
}
