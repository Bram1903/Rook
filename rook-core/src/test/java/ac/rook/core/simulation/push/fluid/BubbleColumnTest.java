/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.push.fluid;

import ac.rook.core.math.Area;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.fluid.bubble.BubbleColumns;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class BubbleColumnTest {

    private static final double RIPTIDE = 3.2;

    private final BubbleColumns columns = new BubbleColumns();
    private final Area velocity = new Area().set(0.0, RIPTIDE, 0.0);

    @Test
    void aColumnUpLimitsARiptide() {
        columns.up().add(TriState.FALSE, true);

        assertThat(minAfterColumns()).isEqualTo(0.7);
    }

    @Test
    void aColumnDownBesideItPullsBelowThatLimit() {
        columns.up().add(TriState.FALSE, true);
        columns.down().add(TriState.FALSE, true);

        assertThat(minAfterColumns()).isCloseTo(0.67, within(1.0E-9));
    }

    private double minAfterColumns() {
        new BubbleColumn().include(new Tick(), columns, velocity);
        return velocity.y().min();
    }
}
