/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.support;

import ac.rook.core.math.Area;
import ac.rook.core.math.MutableBox;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

// a move with Entity.checkSupportingBlock behind it, from what the entity stood on to what it stands on
@Getter
public final class SupportedMove {

    private final MutableBox from = MutableBox.empty();
    private final MutableBox to = MutableBox.empty();

    @Getter(AccessLevel.NONE)
    private final Area back = new Area();

    private SupportingBlocks supportBefore = new SupportingBlocks();
    private SupportingBlocks support = new SupportingBlocks();

    @Setter
    private boolean onGround;

    @Setter
    private boolean certain;

    @Setter
    private boolean mayStandOnLava; // LiquidBlock.getCollisionShape, for a strider

    public void nextTick() {
        SupportingBlocks before = supportBefore;
        supportBefore = support;
        support = before;
    }

    // Entity.checkSupportingBlock moves the box back by the move
    Area back() {
        back.x().set(from.minX() - to.maxX(), from.maxX() - to.minX());
        back.y().set(0.0);
        back.z().set(from.minZ() - to.maxZ(), from.maxZ() - to.minZ());
        return back;
    }

    double error() {
        return (to.maxX() - to.minX()) / 2.0;
    }

    boolean stayed() {
        return from.minX() == to.minX()
                && from.maxX() == to.maxX()
                && from.minZ() == to.minZ()
                && from.maxZ() == to.maxZ();
    }
}
