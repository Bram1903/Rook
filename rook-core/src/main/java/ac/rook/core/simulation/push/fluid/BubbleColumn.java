/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.fluid;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.vehicle.Mover;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.fluid.bubble.BubbleCells;
import ac.rook.core.world.collision.fluid.bubble.BubbleColumns;

public final class BubbleColumn {

    // Entity.onInsideBubbleColumn and Entity.onAboveBubbleCol
    private static final Push UP_INSIDE = new Push(0.06, 0.7);
    private static final Push UP_ABOVE = new Push(0.1, 1.8);
    private static final Push DOWN_INSIDE = new Push(0.03, 0.3);
    private static final Push DOWN_ABOVE = new Push(0.03, 0.9);

    public void widen(Tick tick, TriState flying, Area velocity) {
        if (!flying.isTrue()) {
            BubbleColumns columns = tick.collision().bubbleColumns();
            boolean oneWay = columns.up().isEmpty() || columns.down().isEmpty();
            boolean onFoot =
                    !tick.mover().vehicle() && tick.vehicle().passenger().isFalse();
            widen(columns, movesAbove(tick), oneWay && onFoot && flying.isFalse(), velocity);
        }
    }

    public void include(Tick tick, BubbleColumns columns, Area velocity) {
        widen(columns, movesAbove(tick), false, velocity);
    }

    // AbstractBoat.onAboveBubbleColumn leaves the motion as it is
    private static boolean movesAbove(Tick tick) {
        return tick.mover() != Mover.BOAT;
    }

    private static void widen(BubbleColumns columns, boolean movesAbove, boolean certain, Area velocity) {
        Span y = velocity.y();
        BubbleCells up = columns.up();
        BubbleCells down = columns.down();
        // Entity.checkInsideBlocks visits columns side by side in either order, and each limits the speed it finds
        double minPushed = nearest(y.min(), up, UP_INSIDE, UP_ABOVE, movesAbove, certain);
        double maxPushed = -nearest(-y.max(), down, DOWN_INSIDE, DOWN_ABOVE, movesAbove, certain);
        y.set(
                -farthest(-minPushed, down, DOWN_INSIDE, DOWN_ABOVE, movesAbove, certain),
                farthest(maxPushed, up, UP_INSIDE, UP_ABOVE, movesAbove, certain));
    }

    // the pushes inside before those above, which reach further
    private static double farthest(
            double speed, BubbleCells cells, Push inside, Push above, boolean movesAbove, boolean certain) {
        double pushed = inside.farthest(speed, cells.inside(), certain && cells.certainlyInside() > 0);
        return movesAbove ? above.farthest(pushed, cells.above(), certain && cells.certainlyAbove() > 0) : pushed;
    }

    private static double nearest(
            double speed, BubbleCells cells, Push inside, Push above, boolean movesAbove, boolean certain) {
        double pushed = speed;
        if (certain) {
            pushed += cells.certainlyInside() * inside.speed() + cells.certainlyAbove() * above.speed();
        }
        pushed = cells.inside() > 0 ? Math.min(inside.max(), pushed) : pushed;
        return movesAbove && cells.above() > 0 ? Math.min(above.max(), pushed) : pushed;
    }

    private record Push(double speed, double max) {

        double farthest(double from, int cells, boolean certain) {
            double pushed = cells > 0 ? Math.min(max, from + cells * speed) : from;
            return certain ? pushed : Math.max(from, pushed);
        }
    }
}
