/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.max;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.push.block.BlockPush;
import ac.rook.core.simulation.push.entity.PushEntities;
import ac.rook.core.simulation.push.entity.RocketBoost;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.simulation.velocity.knockback.ApplyKnockback;
import ac.rook.core.simulation.velocity.start.StartVelocities;

// LocalPlayer.tick, a player whose level loads does not tick, so only a teleport, a knockback, a rocket, a moving block
// and the entities it touches change its motion
final class LoadingVelocities {

    private final StartVelocities startVelocities;
    private final MaxPlayerVelocity maxPlayerVelocity;
    private final ApplyKnockback applyKnockback;
    private final PushEntities pushEntities = new PushEntities();
    private final BlockPush blockPush;
    private final Area motion = new Area();

    LoadingVelocities(
            StartVelocities startVelocities,
            MaxPlayerVelocity maxPlayerVelocity,
            ApplyKnockback applyKnockback,
            BlockPush blockPush) {
        this.startVelocities = startVelocities;
        this.maxPlayerVelocity = maxPlayerVelocity;
        this.applyKnockback = applyKnockback;
        this.blockPush = blockPush;
    }

    public void collect(Tick tick, PossibleVelocities before, PossibleVelocities into) {
        PossibleVelocities start = startVelocities.of(tick, before);
        if (start == null) {
            maxPlayerVelocity.collect(tick, before, into);
            return;
        }
        long newestCertain = tick.knockbacks().newestCertain();
        for (int index = 0; index < start.count(); index++) {
            long appliedBefore = start.applied(index);
            long appliedThrough = Math.max(appliedBefore, newestCertain);
            applyKnockback.apply(tick, appliedBefore, appliedThrough, motion.set(start.area(index)));
            RocketBoost.widenAnyLook(tick, motion);
            pushEntities.widen(tick, motion);
            blockPush.widen(tick, motion);
            into.add(motion, appliedThrough, start.spins(index));
        }
    }
}
