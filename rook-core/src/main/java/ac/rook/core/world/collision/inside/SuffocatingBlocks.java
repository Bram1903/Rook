/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.inside;

import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.collision.shape.CollisionShapes;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockTags;
import ac.rook.protocol.world.block.BlockType;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

// BlockBehaviour.isSuffocating
final class SuffocatingBlocks {

    // Blocks::never, or a shape that is no full block with no entity
    private static final Set<BlockType> NEVER = Set.of(
            BlockType.WATER,
            BlockType.LAVA,
            BlockType.POWDER_SNOW,
            BlockType.SCAFFOLDING,
            BlockType.MOVING_PISTON,
            BlockType.MANGROVE_ROOTS);
    private static final Set<BlockType> ALWAYS =
            Set.of(BlockType.FARMLAND, BlockType.SOUL_SAND, BlockType.DIRT_PATH, BlockType.MUD); // Blocks::always

    private final boolean byTag;

    SuffocatingBlocks(Protocol protocol) {
        this.byTag = protocol.isAtLeast(Release.V26_3);
    }

    // the highest it may push out to, 0 for one that never does
    static double maxTop(PossibleBlock block) {
        return switch (block) {
            case PossibleBlock.Certain(BlockState state) -> top(state);
            case PossibleBlock.Either(BlockState first, BlockState second) -> Math.max(top(first), top(second));
            case PossibleBlock.Unknown(List<BlockSummary> oneOf) -> maxTop(oneOf);
        };
    }

    private static double maxTop(@Nullable List<BlockSummary> oneOf) {
        if (oneOf == null) {
            return 1.0;
        }
        double max = 0.0;
        for (int index = 0; index < oneOf.size(); index++) {
            max = Math.max(max, top(oneOf.get(index)));
        }
        return max;
    }

    double minTop(PacketWorld world, PossibleBlock block) {
        return block instanceof PossibleBlock.Certain(BlockState state) && certain(world, state.type())
                ? top(state)
                : 0.0;
    }

    // a shulker box only while it is closed
    private boolean certain(PacketWorld world, BlockType type) {
        if (type.identifier().path().endsWith("shulker_box")) {
            return false;
        }
        return !byTag
                || ALWAYS.contains(type)
                || world.data()
                        .registry(Registries.BLOCK)
                        .tag(BlockTags.CAUSES_SUFFOCATION)
                        .contains(type);
    }

    private static boolean never(BlockType type) {
        String path = type.identifier().path();
        return NEVER.contains(type)
                || path.endsWith("glass")
                || path.endsWith("leaves")
                || path.endsWith("copper_grate");
    }

    private static double top(BlockState state) {
        return top(state.type(), CollisionShapes.boxes(state));
    }

    private static double top(BlockSummary block) {
        return top(block.type(), block.collider() != null ? List.of(block.collider()) : List.of());
    }

    private static double top(BlockType type, List<Box> boxes) {
        if (never(type) || !ALWAYS.contains(type) && !boxes.equals(Shape.FULL_BLOCK.boxes())) {
            return 0.0;
        }
        return top(boxes);
    }

    private static double top(List<Box> boxes) {
        double top = 0.0;
        for (int index = 0; index < boxes.size(); index++) {
            top = Math.max(top, boxes.get(index).maxY());
        }
        return top;
    }
}
