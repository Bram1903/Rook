/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.fluid;

import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.player.TickFlight;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.fluid.Fluids;

public final class PlayerCurrent {

    public static final double WATER_FLOW_SCALE = 0.014; // Entity.WATER_FLOW_SCALE
    public static final double LAVA_FAST_FLOW_SCALE = 0.007; // Entity.LAVA_FAST_FLOW_SCALE
    static final double LAVA_SLOW_FLOW_SCALE = 0.0023333333333333335; // Entity.LAVA_SLOW_FLOW_SCALE

    private final FluidPush push = FluidPush.ofPlayer();

    public void widen(Tick tick, Branch branch) {
        if (!flewInBaseTick(tick.flight(), branch)) {
            pushInBaseTick(tick, branch);
        }
    }

    // LocalPlayer.aiStep starts and stops a flight behind Entity.baseTick
    private static boolean flewInBaseTick(TickFlight flight, Branch branch) {
        return !flight.startedFlying() && (flight.stoppedFlying() || branch.flying());
    }

    private void pushInBaseTick(Tick tick, Branch branch) {
        BlockCollision collision = tick.collision();
        // a riptide moves the player up ahead of Entity.baseTick, maybe out of the fluid or into another flow
        boolean mayHaveLeft = branch.launches() && tick.previous().onGround();
        Fluids fluids = tick.spin().mayHop() && mayHaveLeft ? collision.fluidsOnHop() : collision.fluids();
        push.applyInBaseTick(fluids, mayHaveLeft, branch.movement());
    }
}
