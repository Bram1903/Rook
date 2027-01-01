/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.branch.condition;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import lombok.AccessLevel;
import lombok.Getter;

final class FluidConditions {

    private TriState water = TriState.FALSE;
    private TriState lava = TriState.FALSE;
    private TriState deep = TriState.FALSE;
    private boolean mayStartDry;

    @Getter(AccessLevel.PACKAGE)
    private TriState swimsUp = TriState.FALSE;

    void update(Tick tick, boolean jumping) {
        BlockCollision collision = tick.collision();
        water = tick.travelsInWater();
        lava = tick.travelsInLava();
        mayStartDry = tick.fluid().mayStartDry();
        deep = collision.fluidDeeperThan(tick.fluid().jumpThreshold());
        swimsUp = jumping ? jumpsInLiquid(tick) : TriState.FALSE;
    }

    private TriState jumpsInLiquid(Tick tick) {
        if (!tick.previous().onGround()) {
            return TriState.TRUE;
        }
        return tick.groundMayChangeUnsent() ? deep.or(TriState.UNKNOWN) : deep;
    }

    TriState inWater(Tick tick) {
        return water.and(tick.flight().flying().not());
    }

    TriState inLava(Tick tick) {
        return lava.and(tick.flight().flying().not());
    }

    TriState swimming(Tick tick) {
        TriState maySwimHere = mayStartDry ? TriState.UNKNOWN : inWater(tick);
        return TriState.of(tick.fluid().maySwim()).and(maySwimHere);
    }

    boolean allows(int conditions, TriState jumpsOnLand) {
        boolean inWater = Condition.IN_WATER.in(conditions);
        boolean inFluid = inWater || Condition.IN_LAVA.in(conditions);
        boolean swimsUp = Condition.SWIMS_UP.in(conditions);
        TriState jumps = inFluid ? jumpsInFluid(jumpsOnLand) : jumpsOnLand;
        return allowsFluids(conditions)
                && (!Condition.SWIMMING.in(conditions) || inWater || mayStartDry && !Condition.FLYING.in(conditions))
                && PossibleConditions.allows(inFluid ? this.swimsUp : TriState.FALSE, swimsUp)
                && PossibleConditions.allows(swimsUp ? TriState.FALSE : jumps, Condition.JUMPS.in(conditions));
    }

    private TriState jumpsInFluid(TriState jumpsOnLand) {
        if (deep.isTrue()) {
            return TriState.FALSE;
        }
        return deep.isFalse() ? jumpsOnLand : jumpsOnLand.and(TriState.UNKNOWN);
    }

    boolean allowsFluids(int conditions) {
        boolean flying = Condition.FLYING.in(conditions);
        boolean launches = Condition.LAUNCHES.in(conditions);
        boolean inWater = Condition.IN_WATER.in(conditions);
        boolean inLava = Condition.IN_LAVA.in(conditions);
        return PossibleConditions.allows(flying ? TriState.FALSE : touches(water, launches), inWater)
                && PossibleConditions.allows(flying || inWater ? TriState.FALSE : touches(lava, launches), inLava);
    }

    private static TriState touches(TriState fluid, boolean launches) {
        return launches ? fluid.and(TriState.UNKNOWN) : fluid;
    }
}
