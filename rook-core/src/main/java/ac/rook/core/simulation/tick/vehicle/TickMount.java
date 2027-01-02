/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.vehicle;

import ac.rook.core.math.Area;
import ac.rook.core.math.Span;
import ac.rook.core.world.collision.fluid.bubble.BubbleColumns;
import lombok.Getter;
import lombok.Setter;

// what may have moved a mount from the ride until its rider sends where it is
@Getter
@Setter
public final class TickMount {

    private final Area interpolation = new Area().set(0.0, 0.0, 0.0);
    private final Area gained = new Area().set(0.0, 0.0, 0.0);
    private final Area motion = new Area().set(0.0, 0.0, 0.0);
    private final Span vertical = new Span(0.0);
    private final BubbleColumns bubbleColumns = new BubbleColumns();
    private int ticks;
    private int unsentTicks; // ClientLevel.tickEntities, while LocalPlayer.tick waits for the level to load
    private int geysers;
    private double bounce;
    private double current;
    private long currentTicks; // Entity.baseTick, of the current it stood in before the ride
    private double highestMove; // from where it started the tick, if it certainly falls
    private boolean atRest; // on no interpolation, which it would send in place of its own motion
    private boolean certainlyFalls; // with no block or fluid near that could stop it

    public boolean mayBeLifted() {
        return bounce > 0.0
                || geysers > 0
                || !bubbleColumns.up().isEmpty()
                || !bubbleColumns.down().isEmpty();
    }
}
