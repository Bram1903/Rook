/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.max;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;
import lombok.Getter;

public abstract class MaxVelocity {

    @Getter
    protected final Area motion = new Area();

    protected final Area nextMotion = new Area();
    protected double sideways;
    protected double upward;
    protected double downward;

    public void collect(Tick tick, PossibleVelocities before, PossibleVelocities into) {
        Knockbacks knockbacks = tick.knockbacks();
        collect(tick, before, knockbacks.newestCertain(), into);
        if (knockbacks.anyUnknown()) {
            collect(tick, before, knockbacks.newestPossible(), into);
        }
    }

    protected abstract void collect(Tick tick, PossibleVelocities before, long appliedThrough, PossibleVelocities into);

    // each knockback once, since a velocity already has those it applied
    protected final void push(Knockbacks knockbacks, long applied, long appliedThrough, double fall) {
        for (int index = 0; index < knockbacks.count(); index++) {
            Knockback knockback = knockbacks.get(index);
            if (knockback.number() > applied && knockback.number() <= appliedThrough) {
                if (knockback.kind() == Knockback.Kind.SET) {
                    replace(knockback.motion(), fall);
                } else {
                    add(knockback.motion());
                }
            }
        }
    }

    private void replace(Area push, double fall) {
        sideways = Math.max(sideways, maxSideways(push));
        upward = Math.max(upward, push.y().max());
        downward = Math.max(downward, maxDown(push) + fall);
    }

    protected final void add(Area push) {
        sideways += maxSideways(push);
        upward += Math.max(0.0, push.y().max());
        downward += maxDown(push);
    }

    private static double maxDown(Area push) {
        return Math.max(0.0, -push.y().min());
    }

    protected final void includeNext() {
        nextMotion.x().include(-sideways).include(sideways);
        nextMotion.y().include(-downward).include(upward);
        nextMotion.z().include(-sideways).include(sideways);
    }

    protected static double maxSideways(Area motion) {
        return Math.max(maxAbs(motion.x()), maxAbs(motion.z()));
    }

    protected static double maxAbs(Span axis) {
        return Math.max(Math.abs(axis.min()), Math.abs(axis.max()));
    }
}
