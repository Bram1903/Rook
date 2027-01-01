/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.block;

import ac.rook.core.world.block.shape.CertainShape;
import ac.rook.core.world.block.shape.Outline;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.layout.Offset;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class BlockSummaries {

    private static final Set<BlockType> REPLACED_BY_ANOTHER_ITEM =
            Set.of(BlockType.GLOW_LICHEN, BlockType.SCULK_VEIN, BlockType.RESIN_CLUMP); // MultifaceBlock.canBeReplaced
    private static final Set<BlockType> SOLID_BUT_PASSABLE =
            Set.of(BlockType.COBWEB, BlockType.BAMBOO_SAPLING); // BlockStateBase.blocksMotion
    private static final Set<String> NEED_FLOOR =
            Set.of("scaffolding", "snow", "cake", "repeater", "comparator", "sea_pickle");
    private static final Map<BlockType, BlockType> AFTER_SHAPE_UPDATE = Map.of(
            BlockType.BAMBOO_SAPLING, BlockType.BAMBOO, // BambooSaplingBlock.updateShape
            BlockType.BIG_DRIPLEAF, BlockType.BIG_DRIPLEAF_STEM, // BigDripleafBlock.updateShape
            BlockType.KELP, BlockType.KELP_PLANT, // GrowingPlantHeadBlock.updateShape
            BlockType.TWISTING_VINES, BlockType.TWISTING_VINES_PLANT,
            BlockType.WEEPING_VINES, BlockType.WEEPING_VINES_PLANT,
            BlockType.CAVE_VINES, BlockType.CAVE_VINES_PLANT,
            BlockType.KELP_PLANT, BlockType.KELP, // GrowingPlantBodyBlock.updateShape
            BlockType.TWISTING_VINES_PLANT, BlockType.TWISTING_VINES,
            BlockType.WEEPING_VINES_PLANT, BlockType.WEEPING_VINES,
            BlockType.CAVE_VINES_PLANT, BlockType.CAVE_VINES);

    private final Map<BlockType, BlockSummary> byType = new HashMap<>();
    private final Map<BlockType, BlockType> afterShapeUpdate = new HashMap<>(AFTER_SHAPE_UPDATE);

    public BlockSummaries(BlockState[] states, short[] kindsOfType, boolean[] updatesShape) {
        for (int id = 0; id < states.length; id++) {
            BlockState state = states[id];
            BlockSummary previous = byType.get(state.type());
            byType.put(
                    state.type(),
                    new BlockSummary(
                            state.type(),
                            state,
                            kindsOfType[id],
                            minmax(previous == null ? null : previous.collider(), colliderOf(state)),
                            previous == null
                                    ? Outline.of(state)
                                    : previous.outline().or(Outline.of(state)),
                            previous == null ? Outline.possible(state.block()) : previous.possibleOutlines(),
                            updatesShape[id] || previous != null && previous.updatesShape(),
                            state.has(BlockProperty.DOUBLE_BLOCK_HALF) || state.has(BlockProperty.PART),
                            needsFloor(state),
                            null));
        }
        byType.keySet().forEach(this::addSolidified);
    }

    // ConcretePowderBlock.updateShape
    private void addSolidified(BlockType type) {
        String name = type.identifier().path();
        if (name.endsWith("_concrete_powder")) {
            String concrete = name.replace("_powder", "");
            afterShapeUpdate.put(type, new BlockType(Identifier.withDefaultNamespace(concrete)));
        }
    }

    // Level.destroyBlock leaves the fluid of the block
    public PossibleBlock.Unknown updated(BlockState state) {
        List<BlockSummary> oneOf = new ArrayList<>();
        boolean wet = !state.fluidState().isEmpty();
        BlockSummary itself = wet ? of(state.type()) : of(state.type()).dry();
        oneOf.add(itself);
        BlockSummary after = afterShapeUpdate(itself);
        if (after != null) {
            oneOf.add(after);
        }
        oneOf.add(of(BlockType.AIR));
        if (wet) {
            oneOf.add(of(state.fluidState().type().equals(Fluid.LAVA) ? BlockType.LAVA : BlockType.WATER));
        }
        return new PossibleBlock.Unknown(List.copyOf(oneOf));
    }

    boolean unchangedByUpdate(BlockState state) {
        return CertainShape.connects(state) && !needsFloor(state);
    }

    public BlockSummary of(BlockType type) {
        return Objects.requireNonNull(byType.get(type), () -> "Unknown block " + type);
    }

    public @Nullable BlockSummary afterShapeUpdate(BlockSummary block) {
        BlockType after = afterShapeUpdate.get(block.type());
        return after == null ? null : byType.get(after);
    }

    // BlockBehaviour.canBeReplaced
    public static boolean mayBeReplaced(BlockState state) {
        return state.isReplaceable() || REPLACED_BY_ANOTHER_ITEM.contains(state.type());
    }

    // BlockBehaviour.canBeReplaced for a fluid, which washes away all that is not solid
    public static boolean mayBeWashedAway(BlockState state) {
        return mayBeReplaced(state) || !state.blocksMotion() && !SOLID_BUT_PASSABLE.contains(state.type());
    }

    // BucketItem.emptyContents, BucketPickup.pickupBlock
    public static boolean mayBeFilled(BlockState state) {
        return mayBeReplaced(state)
                || state.has(BlockProperty.WATERLOGGED)
                || state.type().equals(BlockType.POWDER_SNOW);
    }

    // BlockBehaviour.canSurvive of those that collide
    private static boolean needsFloor(BlockState state) {
        String name = state.type().identifier().path();
        return state.has(BlockProperty.DOUBLE_BLOCK_HALF)
                || NEED_FLOOR.contains(name)
                || name.endsWith("_carpet")
                || name.endsWith("candle");
    }

    private static @Nullable Box colliderOf(BlockState state) {
        Shape shape = state.collisionShape();
        if (shape == null) {
            return Shape.FULL_BLOCK.boxes().getFirst();
        }
        Box collider = null;
        List<Box> boxes = shape.boxes();
        for (int index = 0; index < boxes.size(); index++) {
            collider = minmax(collider, boxes.get(index));
        }
        Offset offset = state.offset();
        if (collider == null || offset == null || !offset.movesCollisionShape()) {
            return collider;
        }
        return collider.inflate(offset.maxHorizontalOffset(), 0.0, offset.maxHorizontalOffset())
                .expandTowards(0.0, -offset.maxVerticalOffset(), 0.0);
    }

    private static @Nullable Box minmax(@Nullable Box first, @Nullable Box second) {
        if (first == null) {
            return second;
        }
        return second == null ? first : first.minmax(second);
    }
}
