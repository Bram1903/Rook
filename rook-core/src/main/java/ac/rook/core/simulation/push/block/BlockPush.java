/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.block;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.collision.BlockCollision;

public final class BlockPush {

    public void widen(Tick tick, Area velocity) {
        BlockCollision collision = tick.collision();
        Displacement pushed = collision.pushed();
        if (pushed.isZero()) {
            return;
        }
        double minFactor = Math.min(collision.ground().speed().min(), 1.0);
        velocity.x().multiply(minFactor, 1.0);
        velocity.z().multiply(minFactor, 1.0);
        boolean slime = collision.pushedBySlime();
        widen(pushed.x(), slime, velocity.x());
        widen(pushed.y(), slime, velocity.y());
        widen(pushed.z(), slime, velocity.z());
    }

    public void move(Tick tick, Area movement) {
        Displacement pushed = tick.collision().pushed();
        movement.x().add(Math.min(pushed.x().min(), 0.0), Math.max(pushed.x().max(), 0.0));
        movement.y().add(Math.min(pushed.y().min(), 0.0), Math.max(pushed.y().max(), 0.0));
        movement.z().add(Math.min(pushed.z().min(), 0.0), Math.max(pushed.z().max(), 0.0));
    }

    // Entity.move stops an axis that collides, PistonMovingBlockEntity.moveCollidedEntities throws it by slime
    private static void widen(Span pushed, boolean slime, Span velocity) {
        boolean ahead = pushed.max() > 0.0;
        boolean behind = pushed.min() < 0.0;
        if (!ahead && !behind) {
            return;
        }
        velocity.include(0.0);
        if (slime && ahead) {
            velocity.include(1.0);
        }
        if (slime && behind) {
            velocity.include(-1.0);
        }
    }
}
