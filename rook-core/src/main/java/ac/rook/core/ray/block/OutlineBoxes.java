/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.ray.block;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.moving.MovingBlocks;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.layout.Offset;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.List;

final class OutlineBoxes {

    private static final double MAX_OVERHANG = 0.5; // ShulkerBoxBlock.getShape, the lid open

    @Getter(AccessLevel.PACKAGE)
    private final PossiblePosition box = new PossiblePosition();

    private final MovingBlocks moving;

    private @Nullable BlockState second;
    private List<Box> boxes = Shape.FULL_BLOCK.boxes();

    @Getter(AccessLevel.PACKAGE)
    private double overhang;

    private double x;
    private double y;
    private double z;
    private int blockX;
    private int blockY;
    private int blockZ;
    private int index;
    private @Nullable List<BlockSummary> types;
    private int type;
    private int outline;

    OutlineBoxes(MovingBlocks moving) {
        this.moving = moving;
    }

    void start(PossibleBlock block, int blockX, int blockY, int blockZ) {
        switch (block) {
            case PossibleBlock.Certain(BlockState state) -> {
                start(state, blockX, blockY, blockZ);
                overhang = overhang == 0.0 || staysWithin(state) ? 0.0 : MAX_OVERHANG;
            }
            case PossibleBlock.Either(BlockState first, BlockState second) -> {
                start(first, blockX, blockY, blockZ);
                this.second = second;
            }
            case PossibleBlock.Unknown unknown -> {
                start((BlockState) null, blockX, blockY, blockZ);
                boolean known = unknown.outlineKnown();
                overhang = known ? 0.0 : MAX_OVERHANG;
                types = known ? unknown.oneOf() : null;
                boxes = known ? List.of() : boxes;
            }
        }
    }

    void start(@Nullable BlockState state, int blockX, int blockY, int blockZ) {
        this.blockX = blockX;
        this.blockY = blockY;
        this.blockZ = blockZ;
        second = null;
        types = null;
        type = 0;
        outline = 0;
        set(state);
    }

    void start(Shape shape, int blockX, int blockY, int blockZ) {
        start((BlockState) null, blockX, blockY, blockZ);
        overhang = 0.0;
        boxes = shape.boxes();
    }

    // ScaffoldingBlock.getShape
    private boolean staysWithin(BlockState state) {
        return BlockType.SCAFFOLDING.equals(state.type()) || moving.certainlyClosed(state, blockX, blockY, blockZ);
    }

    private void set(@Nullable BlockState state) {
        Shape shape = state == null ? null : state.outlineShape();
        overhang = shape == null ? MAX_OVERHANG : 0.0;
        boxes = shape == null ? Shape.FULL_BLOCK.boxes() : shape.boxes();
        index = 0;
        Offset offset = state == null ? null : state.offset();
        boolean offsetMoves = offset != null && offset.movesOutlineShape();
        x = blockX + (offsetMoves ? offset.x(blockX, blockZ) : 0.0);
        y = blockY + (offsetMoves ? offset.y(blockX, blockZ) : 0.0);
        z = blockZ + (offsetMoves ? offset.z(blockX, blockZ) : 0.0);
    }

    private boolean nextOutline() {
        if (types == null || type == types.size()) {
            return false;
        }
        List<Shape> outlines = types.get(type).possibleOutlines();
        boxes = outlines.get(outline++).boxes();
        index = 0;
        if (outline == outlines.size()) {
            outline = 0;
            type++;
        }
        return true;
    }

    boolean next() {
        while (index == boxes.size()) {
            if (second != null) {
                BlockState state = second;
                second = null;
                set(state);
            } else if (!nextOutline()) {
                return false;
            }
        }
        Box next = boxes.get(index++);
        box.set(x + next.minX(), y + next.minY(), z + next.minZ(), x + next.maxX(), y + next.maxY(), z + next.maxZ());
        return true;
    }
}
