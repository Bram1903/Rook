/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity.max;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.push.block.BlockPush;
import ac.rook.core.simulation.push.fluid.BubbleColumn;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.MaxSpeed;
import ac.rook.core.simulation.velocity.PossibleVelocities;
import ac.rook.core.state.TriState;

public final class MaxVehicleVelocity extends MaxVelocity {

    private final MaxSpeed maxSpeed;
    private final BubbleColumn bubbleColumn = new BubbleColumn();
    private final BlockPush blockPush = new BlockPush();
    private final Area perTick = new Area();
    private final Area jump = new Area();

    public MaxVehicleVelocity(MaxSpeed maxSpeed) {
        this.maxSpeed = maxSpeed;
    }

    @Override
    public void collect(Tick tick, PossibleVelocities before, PossibleVelocities into) {
        motion.clear();
        super.collect(tick, before, into);
    }

    @Override
    protected void collect(Tick tick, PossibleVelocities before, long appliedThrough, PossibleVelocities into) {
        nextMotion.clear();
        for (int index = 0; index < before.count(); index++) {
            if (!tick.knockbacks().anyUnknown(appliedThrough + 1, before.applied(index))) {
                drive(tick, before.area(index));
                push(
                        tick.knockbacks(),
                        before.applied(index),
                        appliedThrough,
                        Math.max(0.0, -perTick.y().min()));
                includeNext();
            }
        }
        if (!nextMotion.x().isEmpty()) {
            bubbleColumn.widen(tick, TriState.FALSE, nextMotion);
            blockPush.widen(tick, nextMotion);
            motion.include(nextMotion);
            into.add(nextMotion, appliedThrough, false);
        }
    }

    private void drive(Tick tick, Area before) {
        maxSpeed.maxTick(tick, perTick);
        maxSpeed.maxJump(tick, jump.set(0.0, 0.0, 0.0));
        sideways = maxSideways(before);
        double added = perTick.x().max();
        sideways = Math.max(sideways, Math.min(sideways + added, added * maxSpeed.maxTicks(tick)));
        upward = Math.max(Math.max(0.0, before.y().max()) + lift(tick, perTick), 0.0);
        downward = Math.max(0.0, -perTick.y().min() - before.y().min());
        add(jump);
        add(tick.vehicle().teleportMotion());
    }

    public static double lift(Tick tick, Area perTick) {
        boolean falls = perTick.y().max() <= 0.0 && tick.vehicle().ticked().isTrue();
        return falls ? -tick.attributes().gravity().min() : perTick.y().max();
    }
}
