/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.block.shape;

import ac.rook.core.world.block.BlockKinds;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.layout.Offset;

import java.util.ArrayList;
import java.util.List;

// the part of a block that stops a look whatever the client knows of it
public final class CertainOutline {

    public static final Shape NONE = Shape.of(List.of());

    private static final Shape SCAFFOLDING = Shape.of(List.of( // ScaffoldingBlock.SHAPE_STABLE
            new Box(0.0, 0.875, 0.0, 1.0, 1.0, 1.0),
            new Box(0.0, 0.0, 0.0, 0.125, 1.0, 0.125),
            new Box(0.875, 0.0, 0.0, 1.0, 1.0, 0.125),
            new Box(0.0, 0.0, 0.875, 0.125, 1.0, 1.0),
            new Box(0.875, 0.0, 0.875, 1.0, 1.0, 1.0)));

    private CertainOutline() {}

    public static Shape of(BlockState state) {
        Shape outline = state.outlineShape();
        if (outline == null) {
            return ofUnknown(state.type());
        }
        Offset offset = state.offset();
        return offset != null && offset.movesOutlineShape() ? NONE : outline;
    }

    // ShulkerBoxBlockEntity.getBoundingBox only grows as the box opens
    private static Shape ofUnknown(BlockType type) {
        if (type.equals(BlockType.SCAFFOLDING)) {
            return SCAFFOLDING;
        }
        return BlockKinds.isShulkerBox(type) ? Shape.FULL_BLOCK : NONE;
    }

    public static Shape common(List<BlockState> states) {
        Shape common = states.isEmpty() ? NONE : of(states.getFirst());
        for (int index = 1; index < states.size(); index++) {
            common = common(common, of(states.get(index)));
        }
        return common;
    }

    public static Shape common(Shape first, Shape second) {
        if (first.equals(second)) {
            return first;
        }
        List<Box> common = new ArrayList<>();
        for (Box box : first.boxes()) {
            for (Box other : second.boxes()) {
                addCommon(box, other, common);
            }
        }
        return Shape.of(common);
    }

    private static void addCommon(Box first, Box second, List<Box> into) {
        double minX = Math.max(first.minX(), second.minX());
        double minY = Math.max(first.minY(), second.minY());
        double minZ = Math.max(first.minZ(), second.minZ());
        double maxX = Math.min(first.maxX(), second.maxX());
        double maxY = Math.min(first.maxY(), second.maxY());
        double maxZ = Math.min(first.maxZ(), second.maxZ());
        if (minX < maxX && minY < maxY && minZ < maxZ) {
            into.add(new Box(minX, minY, minZ, maxX, maxY, maxZ));
        }
    }
}
