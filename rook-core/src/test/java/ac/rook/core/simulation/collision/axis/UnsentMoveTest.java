/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.collision.axis;

import ac.rook.core.math.Span;
import ac.rook.core.simulation.Ticks;
import ac.rook.core.simulation.tick.Tick;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// a tick that sends no position ends within the threshold of the last one, not on it
class UnsentMoveTest {

    private static final double SENT = 0.0032704;
    private static final double MOVED = 0.0034029;

    @Test
    void theVelocityBehindAnUnsentMoveKeepsWhatItMayHaveMoved() {
        Span afterMove = afterMove(false);

        assertThat(afterMove.min()).isLessThan(MOVED);
        assertThat(afterMove.max()).isGreaterThanOrEqualTo(MOVED);
        assertThat(afterMove.max()).isLessThanOrEqualTo(SENT + Ticks.NO_POSITION_ROOM);
    }

    @Test
    void theVelocityBehindASentMoveIsWhatItSent() {
        Span afterMove = afterMove(true);

        assertThat(afterMove.min()).isEqualTo(SENT);
        assertThat(afterMove.max()).isEqualTo(SENT);
    }

    private static Span afterMove(boolean positionSent) {
        Tick tick = Ticks.standing();
        tick.positionSent(positionSent);
        Span moved = new Span().set(MOVED - Ticks.NO_POSITION_ROOM, MOVED + Ticks.NO_POSITION_ROOM);
        Span afterMove = new Span().clear();
        new Free().includeFreeMovement(tick, new Span().set(SENT), moved, afterMove);
        return afterMove;
    }

    private static final class Free extends CollisionAxis {}
}
