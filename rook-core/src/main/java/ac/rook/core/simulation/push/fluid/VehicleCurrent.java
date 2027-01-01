/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.fluid;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.fluid.Fluids;
import ac.rook.protocol.release.Protocol;

public final class VehicleCurrent {

    private static final int INTERPOLATION_TICKS = 3; // Entity.getInterpolation of a living one

    private final FluidPush push = FluidPush.ofMob();
    private final boolean pushedOnEntry;
    private final boolean lavaPushesOnEntry;

    public VehicleCurrent(Protocol protocol) {
        this.pushedOnEntry = Fluids.waterMeasuredAfterMove(protocol);
        this.lavaPushesOnEntry = Fluids.allMeasuredAfterMove(protocol);
    }

    public void widen(Tick tick, Branch branch) {
        if (branch.flying()) {
            return;
        }
        BlockCollision collision = tick.collision();
        Area movement = branch.movement();
        push.applyInBaseTick(collision.fluids(), false, movement);
        if (pushedOnEntry && collision.wasInWater().canBeFalse() && measuresAfterMove(tick.mover())) {
            push.applyOnEntry(collision.fluidsEntered(), lavaPushesOnEntry, 0.0, movement);
        }
    }

    public static void widenMounted(Tick tick, Area movement) {
        if (tick.mover() != Mover.NAUTILUS) {
            long ticks = tick.vehicle().mount().currentTicks()
                    * tick.vehicle().interpolation().sentTicks();
            widen(tick.vehicle().mount().current() * ticks, movement);
        }
    }

    // it goes on to where the last update put it, in ticks no drag takes from
    public static void widenDismounted(Tick tick, Area motion) {
        widen(maxPush(tick.collision().fluids(), true) * INTERPOLATION_TICKS, motion);
    }

    // checkFallDamage, which AbstractBoat and HappyGhast override
    private static boolean measuresAfterMove(Mover mover) {
        return mover != Mover.BOAT && mover != Mover.HAPPY_GHAST;
    }

    public static double maxPush(Fluids fluids, boolean lavaPushes) {
        return (fluids.water().mayFlow() ? PlayerCurrent.WATER_FLOW_SCALE : 0.0)
                + (lavaPushes && fluids.lava().mayFlow() ? PlayerCurrent.LAVA_FAST_FLOW_SCALE : 0.0);
    }

    private static void widen(double max, Area movement) {
        if (max == 0.0) {
            return;
        }
        movement.x().add(-max, max);
        movement.y().add(-max, 0.0);
        movement.z().add(-max, max);
    }
}
