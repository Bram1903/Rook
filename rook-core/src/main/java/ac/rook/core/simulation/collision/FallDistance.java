/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision;

import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class FallDistance {

    private static final double LAVA_SCALE = 0.5; // Entity.baseTick
    private static final double MAX_GLIDING = 1.0; // Entity.checkFallDistanceAccumulation, called as it glides
    private static final double SLOW_FALL = -0.5; // Entity.checkFallDistanceAccumulation

    private final boolean countedByClient; // Entity.move, isControlledByClient
    private double fallen;

    public FallDistance(Protocol protocol) {
        this.countedByClient = protocol.isAtLeast(Release.V1_21_5);
    }

    public void update(Tick tick, boolean wasChecked) {
        if (!countedByClient
                || !wasChecked
                || tick.previous().onGround()
                || tick.teleports().teleported()
                || tick.teleports().wasTeleported()
                || tick.vehicle().dismounted()
                || wasReset(tick)) {
            fallen = 0.0;
            return;
        }
        double previousMovedY = tick.previous().y() - tick.beforePrevious().y();
        if (previousMovedY < 0.0) {
            fallen -= previousMovedY;
        }
        if (tick.collision().lava().touches().canBeTrue()) {
            fallen *= LAVA_SCALE;
        }
        if (tick.flight().fallFlying().canBeTrue() && previousMovedY > SLOW_FALL) {
            fallen = Math.min(fallen, MAX_GLIDING);
        }
    }

    private static boolean wasReset(Tick tick) {
        BlockCollision collision = tick.collision();
        return resetByPlayer(tick)
                || collision.water().touches().canBeTrue()
                || collision.wasInWater().canBeTrue() // Entity.checkFallDamage
                || collision.climbable().before().canBeTrue()
                || collision.previousInside().stuck().canBeTrue()
                || collision.previousInside().honey().canBeTrue()
                || collision.previousInside().fallReset().canBeTrue()
                || collision.previousInside().water().canBeTrue();
    }

    // Player.aiStep, LivingEntity.aiStep
    private static boolean resetByPlayer(Tick tick) {
        return tick.flight().wasFlyingInTravel().or(tick.flight().flying()).canBeTrue()
                || tick.effects().slowFalling().canBeTrue()
                || tick.effects().levitation().max() >= 0.0;
    }

    public boolean aboveGround(Tick tick) {
        return tick.previous().onGround()
                || fallen < tick.attributes().stepHeight().max();
    }
}
