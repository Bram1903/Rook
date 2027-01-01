/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.fluid;

import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.push.entity.SpinBounce;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.fluid.Fluids;
import ac.rook.protocol.release.Protocol;

// LivingEntity.checkFallDamage, behind each move that did not start in water, so ahead of what the client receives next
public final class EntryCurrent {

    private final boolean pushes;
    private final boolean lavaPushes;
    private final FluidPush push = FluidPush.ofPlayer();

    public EntryCurrent(Protocol protocol) {
        this.pushes = Fluids.waterMeasuredAfterMove(protocol);
        this.lavaPushes = Fluids.allMeasuredAfterMove(protocol);
    }

    public void widen(Tick tick, Branch branch) {
        BlockCollision collision = tick.collision();
        // the hop of a riptide leaves the water it started in
        boolean mayHaveEntered =
                collision.wasInWater().canBeFalse() || tick.spin().mayHaveHopped();
        if (pushes && mayHaveEntered && !tick.flight().wasFlyingInTravel().isTrue()) {
            double bounced = tick.spin().mayHaveBounced() ? SpinBounce.BOUNCE : 0.0;
            push.applyOnEntry(collision.fluidsEntered(), lavaPushes, bounced, branch.movement());
        }
    }
}
