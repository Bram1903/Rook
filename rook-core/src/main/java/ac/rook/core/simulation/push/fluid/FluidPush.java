/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.fluid;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.world.collision.fluid.Fluids;
import ac.rook.core.world.collision.fluid.flow.FluidContact;

// Entity.updateFluidHeightAndDoFluidPushing, the flow of one fluid on what stands in it
public final class FluidPush {

    private static final double MIN_PUSH = 0.0045000000000000005; // Entity.updateFluidHeightAndDoFluidPushing
    private static final double MAX_RAISED_SPEED = 0.003 + MIN_PUSH; // Entity.updateFluidHeightAndDoFluidPushing

    private final boolean player;
    private final Area flow = new Area();
    private final Span push = new Span();
    private final Span strength = new Span();

    private FluidPush(boolean player) {
        this.player = player;
    }

    static FluidPush ofPlayer() {
        return new FluidPush(true);
    }

    public static FluidPush ofMob() {
        return new FluidPush(false);
    }

    // Entity.baseTick
    public void applyInBaseTick(Fluids fluids, boolean mayHaveLeft, Area movement) {
        apply(
                fluids.water(),
                mayHaveLeft ? 0.0 : PlayerCurrent.WATER_FLOW_SCALE,
                PlayerCurrent.WATER_FLOW_SCALE,
                movement);
        apply(
                fluids.lava(),
                mayHaveLeft ? 0.0 : PlayerCurrent.LAVA_SLOW_FLOW_SCALE,
                PlayerCurrent.LAVA_FAST_FLOW_SCALE,
                movement);
    }

    // LivingEntity.checkFallDamage, behind each move that did not start in water. A bounce turns what it gave around
    public void applyOnEntry(Fluids entered, boolean lavaPushes, double bounced, Area movement) {
        double water = PlayerCurrent.WATER_FLOW_SCALE;
        apply(entered.water(), bounced * water, water, movement);
        if (lavaPushes) {
            double lava = PlayerCurrent.LAVA_FAST_FLOW_SCALE;
            apply(entered.lava(), bounced * lava, lava, movement);
        }
    }

    private void apply(FluidContact fluid, double min, double max, Area movement) {
        if (!fluid.mayFlow()) {
            return;
        }
        strength.set(min, max);
        if (!fluid.flows().known()) {
            findPossibleFlow(fluid);
        } else if (player) {
            fluid.flows().average(flow);
        } else {
            fluid.flows().direction(flow);
        }
        boolean raised = (player || min < MIN_PUSH) && mayRaise(movement.x()) && mayRaise(movement.z());
        apply(flow.x(), raised, movement.x());
        apply(flow.y(), raised, movement.y());
        apply(flow.z(), raised, movement.z());
    }

    // the average of the cells a player touches lies between the min and the max of them
    private void findPossibleFlow(FluidContact fluid) {
        flow.x().set(fluid.flowX());
        flow.y().set(fluid.flowY());
        flow.z().set(fluid.flowZ());
        if (!player) {
            normalize(flow.x());
            normalize(flow.y());
            normalize(flow.z());
        }
        if (player && fluid.shallow()) {
            strength.multiply(
                    0.0,
                    fluid.height().max() < FluidContact.SHALLOW ? fluid.height().max() : 1.0);
        } else if (!fluid.touches().isTrue()) {
            strength.include(0.0);
        }
    }

    // the flow of all blocks together, which is no shorter than the one of each for a mob
    private static void normalize(Span flow) {
        flow.set(flow.min() < 0.0 ? -1.0 : flow.min(), flow.max() > 0.0 ? 1.0 : flow.max());
    }

    private void apply(Span flow, boolean raised, Span movement) {
        push.set(flow).multiply(strength.min(), strength.max());
        if (raised && push.min() < 0.0) {
            push.include(-MIN_PUSH);
        }
        if (raised && push.max() > 0.0) {
            push.include(MIN_PUSH);
        }
        movement.add(push.min(), push.max());
    }

    private static boolean mayRaise(Span movement) {
        return movement.min() < MAX_RAISED_SPEED && movement.max() > -MAX_RAISED_SPEED;
    }
}
