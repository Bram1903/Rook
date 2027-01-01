/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.action.use.block.change;

import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.property.BlockProperty;

public record BlockChange(BlockUse use, BlockPosition position, BlockState before, BlockState after) {

    public String itemName() {
        return use.item().type().identifier().path();
    }

    public String nameBefore() {
        return before.type().identifier().path();
    }

    public String nameAfter() {
        return after.type().identifier().path();
    }

    public boolean sameBlock() {
        return before.type().equals(after.type());
    }

    public <T> boolean turned(BlockProperty<T> property, T to) {
        return to.equals(after.get(property)) && !to.equals(before.get(property));
    }
}
