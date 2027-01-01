/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.block.shape;

import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.layout.BlockEntry;
import ac.rook.protocol.world.block.property.BlockProperty;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public enum Outline {
    NONE,
    FULL_CUBE,
    ALMOST_CUBE,
    OTHER;

    private static final Set<BlockType> LOWERED_BY_USE = Set.of( // ShovelItem.FLATTENABLES, HoeItem.TILLABLES
            BlockType.COARSE_DIRT,
            BlockType.DIRT,
            BlockType.GRASS_BLOCK,
            BlockType.MYCELIUM,
            BlockType.PODZOL,
            BlockType.ROOTED_DIRT);
    private static final int MAX_POSSIBLE = 64;
    private static final Shape LOWERED =
            Shape.of(List.of(new Box(0.0, 0.0, 0.0, 1.0, 0.9375, 1.0))); // FarmlandBlock.SHAPE

    public static Outline of(BlockState state) {
        Shape shape = state.outlineShape();
        if (LOWERED_BY_USE.contains(state.type()) || LOWERED.equals(shape)) {
            return ALMOST_CUBE;
        }
        if (shape == null) {
            return CertainOutline.of(state).equals(Shape.FULL_BLOCK) ? ALMOST_CUBE : OTHER;
        }
        if (shape.isEmpty()) {
            return NONE;
        }
        return shape.equals(Shape.FULL_BLOCK) ? FULL_CUBE : OTHER;
    }

    public static List<Shape> possible(BlockEntry block) {
        Set<Shape> outlines = new LinkedHashSet<>();
        for (BlockState state : block.states()) {
            Shape shape = state.outlineShape();
            boolean isUnchanged = of(state) != OTHER && shape != null
                    || state.has(BlockProperty.SLAB_TYPE)
                    || CertainShape.connects(state);
            if (!isUnchanged) {
                return List.of();
            }
            outlines.add(shape);
        }
        if (LOWERED_BY_USE.contains(block.type())) {
            outlines.add(LOWERED);
        }
        return outlines.size() > MAX_POSSIBLE ? List.of() : List.copyOf(outlines);
    }

    public Outline or(Outline other) {
        if (this == other) {
            return this;
        }
        return isCube() && other.isCube() ? ALMOST_CUBE : OTHER;
    }

    private boolean isCube() {
        return this == FULL_CUBE || this == ALMOST_CUBE;
    }

    public Shape solid() {
        return switch (this) {
            case FULL_CUBE -> Shape.FULL_BLOCK;
            case ALMOST_CUBE -> LOWERED;
            case NONE, OTHER -> CertainOutline.NONE;
        };
    }
}
