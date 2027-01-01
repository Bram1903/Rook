/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.knockback;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;

public final class ApplyKnockback {

    private final RavagerRoar ravagerRoar = new RavagerRoar();

    public void apply(Tick tick, Branch branch) {
        apply(tick, branch.appliedBefore(), branch.appliedThrough(), branch.movement());
    }

    public void apply(Tick tick, long appliedBefore, long appliedThrough, Area velocity) {
        Knockbacks knockbacks = tick.knockbacks();
        for (int index = 0; index < knockbacks.count(); index++) {
            Knockback knockback = knockbacks.get(index);
            if (knockback.number() > appliedBefore && knockback.number() <= appliedThrough) {
                apply(tick, knockback, velocity);
            }
        }
    }

    private void apply(Tick tick, Knockback knockback, Area velocity) {
        switch (knockback.kind()) {
            case SET -> velocity.set(knockback.motion());
            case ADD -> velocity.add(knockback.motion());
            case BOAT_LAUNCH, SPECTATOR -> velocity.y().set(knockback.motion().y());
            case HOOK_PULL -> HookPull.apply(knockback, velocity);
            case RAVAGER_ROAR -> ravagerRoar.push(knockback.source(), tick.previous(), velocity);
        }
    }
}
