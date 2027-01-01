/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.moving;

import ac.rook.core.state.TriState;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.world.block.BlockState;

public final class MovingBlocks {

    private final MovingPistons pistons;
    private final ShulkerLids shulkerLids;

    public MovingBlocks(MovingPistons pistons, ShulkerLids shulkerLids) {
        this.pistons = pistons;
        this.shulkerLids = shulkerLids;
    }

    public boolean anyPiston() {
        return pistons.any();
    }

    public TriState pistonNear(AxisAlignedBox box) {
        return pistonNear(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }

    public TriState pistonNear(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return pistons.mayReach(minX, minY, minZ, maxX, maxY, maxZ) ? TriState.UNKNOWN : TriState.FALSE;
    }

    public TriState shulkerLidMayFill(AxisAlignedBox box) {
        return shulkerLids.mayFill(box) ? TriState.UNKNOWN : TriState.FALSE;
    }

    // ShulkerBoxBlock.getShape
    public boolean certainlyClosed(BlockState state, int x, int y, int z) {
        return BlockKinds.isShulkerBox(state.type()) && !shulkerLids.mayFillBlock(x, y, z);
    }

    public void pushOn(AxisAlignedBox box, Displacement into) {
        into.clear();
        pistons.pushOn(box, into);
        shulkerLids.pushOn(box, into);
    }

    public void pushEntities(LidPush push) {
        shulkerLids.pushEntities(push);
    }

    public boolean slimeMayPush(AxisAlignedBox box) {
        return pistons.slimeMayPush(box);
    }
}
