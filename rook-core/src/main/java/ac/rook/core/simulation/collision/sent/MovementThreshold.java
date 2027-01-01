/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision.sent;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.tick.Tick;

public final class MovementThreshold {

    private static final int FOLLOWING_TICKS = 2; // a move that was not sent is part of the next two

    private int ticksLeft;

    public void update(Tick tick) {
        if (!tick.positionSent()) {
            ticksLeft = 1 + FOLLOWING_TICKS;
        } else if (ticksLeft > 0) {
            ticksLeft--;
        }
    }

    public void fromSent(Tick tick, Area afterMove) {
        afterMove.set(0.0, 0.0, 0.0);
        widen(afterMove.x());
        widen(afterMove.z());
        if (!tick.current().onGround()) {
            widen(afterMove.y());
        }
        if (tick.keys().mayHoldShift() && tick.previous().onGround()) {
            EdgeVelocity.widen(afterMove);
        }
    }

    public void widen(Area movement) {
        if (ticksLeft > 0) {
            widen(movement.x());
            widen(movement.y());
            widen(movement.z());
        }
    }

    private static void widen(Span axis) {
        axis.add(-SentPosition.THRESHOLD, SentPosition.THRESHOLD);
    }
}
