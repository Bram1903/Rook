/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.max;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.input.DeadZone;
import ac.rook.core.simulation.push.fluid.FluidPush;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.vehicle.UncontrolledMount;
import ac.rook.core.simulation.vehicle.ridden.FloatStrider;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.simulation.velocity.knockback.ApplyKnockback;
import ac.rook.core.state.TriState;

// LivingEntity.aiStep, a mount whose rider does not drive it keeps its motion and moves by none of it
final class UncontrolledVelocities {

    private static final double DRAG = 0.98; // not while it interpolates to where the server has it

    private final ApplyKnockback applyKnockback;
    private final FluidPush fluidPush = FluidPush.ofMob();
    private final DeadZone deadZone = DeadZone.ofMob();
    private final FloatStrider floatStrider = new FloatStrider();
    private final Area nextMotion = new Area();

    public UncontrolledVelocities(ApplyKnockback applyKnockback) {
        this.applyKnockback = applyKnockback;
    }

    public void collect(Tick tick, PossibleVelocities before, PossibleVelocities into) {
        long certain = tick.knockbacks().newestCertain();
        long possible = tick.knockbacks().newestPossible();
        for (int index = 0; index < before.count(); index++) {
            collect(tick, before, index, certain, into);
            if (possible > certain) {
                collect(tick, before, index, possible, into);
            }
        }
    }

    private void collect(Tick tick, PossibleVelocities before, int index, long through, PossibleVelocities into) {
        long applied = Math.max(before.applied(index), through);
        applyKnockback.apply(tick, before.applied(index), applied, nextMotion.set(before.area(index)));
        UncontrolledMount mount = tick.vehicle().uncontrolledMount();
        if (mount.pushedByFluids()) {
            fluidPush.applyInBaseTick(mount.fluids(), false, nextMotion);
            if (mount.mayEnterWater()) {
                fluidPush.applyOnEntry(mount.fluids(), false, 0.0, nextMotion);
            }
        }
        slow(nextMotion.x(), mount.undragged());
        slow(nextMotion.y(), mount.undragged());
        slow(nextMotion.z(), mount.undragged());
        deadZone.apply(nextMotion);
        floatStrider.apply(mount.floats(), nextMotion);
        into.add(nextMotion, applied, false);
        if (mount.mayBeStopped()) {
            into.add(nextMotion.set(0.0, 0.0, 0.0), applied, false);
        }
    }

    private static void slow(Span motion, TriState undragged) {
        switch (undragged) {
            case TRUE -> {}
            case FALSE -> motion.multiply(DRAG);
            case UNKNOWN -> motion.include(motion.min() * DRAG).include(motion.max() * DRAG);
        }
    }
}
