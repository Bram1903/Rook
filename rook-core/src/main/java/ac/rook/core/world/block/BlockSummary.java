/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.block;

import ac.rook.core.world.block.shape.Outline;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

import java.util.List;

public record BlockSummary(
        BlockType type,
        BlockState anyState, // its friction, factors and bounce are those of every state of the type
        int kinds,
        @Nullable Box collider,
        Outline outline,
        List<Shape> possibleOutlines,
        boolean updatesShape,
        boolean fillsTwoCells,
        boolean needsFloor,
        @Nullable ShapeUpdate shapeUpdate) {

    public boolean mayCollideWith(AxisAlignedBox box, int x, int y, int z) {
        return collider != null
                && box.intersects(
                        x + collider.minX(),
                        y + collider.minY(),
                        z + collider.minZ(),
                        x + collider.maxX(),
                        y + collider.maxY(),
                        z + collider.maxZ());
    }

    public boolean isFullBlock() {
        return mayBe(BlockKind.COLLIDER.bit()) && !mayBe(BlockKind.SHAPED.bit());
    }

    public BlockSummary dry() {
        return new BlockSummary(
                type,
                anyState,
                kinds & ~BlockKind.FLUID.bit(),
                collider,
                outline,
                possibleOutlines,
                updatesShape,
                fillsTwoCells,
                needsFloor,
                shapeUpdate);
    }

    BlockSummary updated(ShapeUpdate update) {
        return new BlockSummary(
                type,
                anyState,
                kinds,
                collider,
                outline,
                possibleOutlines,
                updatesShape,
                fillsTwoCells,
                needsFloor,
                update);
    }

    public boolean mayBe(int kinds) {
        return (this.kinds & kinds) != 0;
    }
}
