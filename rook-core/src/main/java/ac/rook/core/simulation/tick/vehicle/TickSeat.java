/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.vehicle;

import ac.rook.core.entity.EntityPush;
import ac.rook.core.math.Area;
import ac.rook.core.world.collision.fluid.bubble.BubbleColumns;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class TickSeat {

    private final Area motion = new Area().set(0.0, 0.0, 0.0);
    private final EntityPush push = new EntityPush();
    private final BubbleColumns bubbleColumns = new BubbleColumns();
    private boolean inFluid;
    private boolean besideBlock;
    private boolean climbable;
}
