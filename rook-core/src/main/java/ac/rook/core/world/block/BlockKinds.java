/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.block;

import ac.rook.core.world.block.shape.CertainShape;
import ac.rook.core.world.chunk.Section;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockStates;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.block.property.state.PotentSulfurState;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// shared between threads: a thread that makes a block twice makes an equal one
public final class BlockKinds {

    // PistonHeadBlock.SHAPES, PitcherCropBlock.SHAPE_CROP
    public static final Set<BlockType> LARGE = Set.of(BlockType.PISTON_HEAD, BlockType.PITCHER_CROP);

    private static final Set<BlockType> STUCK = // Entity.makeStuckInBlock
            Set.of(BlockType.COBWEB, BlockType.SWEET_BERRY_BUSH, BlockType.POWDER_SNOW);

    private static final Set<BlockType> IMMOVABLE = Set.of( // PushReaction.IMMOVEABLE
            BlockType.OBSIDIAN, BlockType.CRYING_OBSIDIAN, BlockType.RESPAWN_ANCHOR, BlockType.REINFORCED_DEEPSLATE);

    // no updateShape of their own, or one that only schedules a tick, which the server runs
    private static final Set<BlockType> NEVER_UPDATED = Set.of(
            BlockType.AIR,
            BlockType.CAVE_AIR,
            BlockType.VOID_AIR,
            BlockType.WATER,
            BlockType.LAVA,
            BlockType.BUBBLE_COLUMN,
            BlockType.POWDER_SNOW,
            BlockType.MOVING_PISTON,
            BlockType.FARMLAND,
            BlockType.DIRT_PATH,
            BlockType.CACTUS,
            BlockType.ENDER_CHEST);

    private final BlockState[] states;
    private final short[] kinds;
    private final short[] kindsOfType;
    private final boolean[] updatesShape;
    private final PossibleBlock.Certain[] certain;
    private final PossibleBlock.Unknown[] updated;
    private final Map<ShapeUpdate, PossibleBlock.Unknown> updatedFrom = new ConcurrentHashMap<>();
    private final BlockSummaries summaries;
    private final CertainShape certainShape = new CertainShape();

    // Level.getBlockState outside the height of the level
    @Getter
    private final int voidAir;

    private final Map<BlockType, Integer> kindsByType = new HashMap<>();
    private final int releaseKinds;

    public BlockKinds(ReleaseBlocks blocks) {
        BlockStates blockStates = blocks.states();
        int count = count(blockStates);

        this.states = new BlockState[count];
        this.kinds = new short[count];
        this.kindsOfType = new short[count];
        this.updatesShape = new boolean[count];
        this.certain = new PossibleBlock.Certain[count];
        this.updated = new PossibleBlock.Unknown[count];

        for (int id = 0; id < count; id++) {
            BlockState state = Objects.requireNonNull(blockStates.byId(id));
            states[id] = state;
            updatesShape[id] = updatesShape(state);
            kinds[id] = (short) (kindsOf(state, blocks) | (updatesShape[id] ? BlockKind.UPDATES_SHAPE.bit() : 0));
            kindsByType.merge(state.type(), (int) kinds[id], (first, second) -> first | second);
        }
        int everyKind = 0;
        for (int id = 0; id < count; id++) {
            kindsOfType[id] = kindsByType.get(states[id].type()).shortValue();
            everyKind |= kinds[id];
        }

        this.summaries = new BlockSummaries(states, kindsOfType, updatesShape);
        this.voidAir = blockStates.idOf(Objects.requireNonNull(blockStates.defaultState(BlockType.VOID_AIR)));
        this.releaseKinds = everyKind;
    }

    public int stateCount() {
        return states.length;
    }

    public BlockState state(int stateId) {
        return states[stateId];
    }

    public int kinds(int stateId) {
        return kinds[stateId];
    }

    public int kindsOfType(int stateId) {
        return kindsOfType[stateId];
    }

    public boolean releaseHas(int kinds) {
        return (releaseKinds & kinds) != 0;
    }

    public boolean areAll(BlockKind kind, Set<BlockType> blocks) {
        for (BlockType block : blocks) {
            if ((kindsByType.getOrDefault(block, 0) & kind.bit()) == 0) {
                return false;
            }
        }
        return true;
    }

    public PossibleBlock.Certain certain(int stateId) {
        PossibleBlock.Certain block = certain[stateId];
        if (block == null) {
            block = new PossibleBlock.Certain(states[stateId]);
            certain[stateId] = block;
        }
        return block;
    }

    public Shape certainShape(BlockState state, int changedSides) {
        return certainShape.of(state, changedSides);
    }

    public BlockSummary summary(BlockType type) {
        return summaries.of(type);
    }

    public List<BlockSummary> oneOf(PossibleBlock block) {
        return switch (block) {
            case PossibleBlock.Certain(BlockState state) -> List.of(summary(state.type()));
            case PossibleBlock.Either(BlockState first, BlockState second) ->
                List.of(summary(first.type()), summary(second.type()));
            case PossibleBlock.Unknown(List<BlockSummary> oneOf) -> oneOf == null ? List.of() : oneOf;
        };
    }

    public @Nullable BlockSummary afterShapeUpdate(BlockSummary block) {
        return summaries.afterShapeUpdate(block);
    }

    // BlockBehaviour.updateShape
    public boolean mayUpdateShape(int stateId) {
        return updatesShape[stateId];
    }

    public PossibleBlock.Unknown updated(int stateId) {
        PossibleBlock.Unknown block = updated[stateId];
        if (block == null) {
            block = summaries.updated(states[stateId]);
            updated[stateId] = block;
        }
        return block;
    }

    public boolean unchangedByUpdate(int stateId) {
        return summaries.unchangedByUpdate(states[stateId]);
    }

    public PossibleBlock.Unknown updated(int stateId, int sides) {
        BlockState state = states[stateId];
        ShapeUpdate update = new ShapeUpdate(stateId, sides, certainShape(state, sides));
        return updatedFrom.computeIfAbsent(
                update,
                _ -> new PossibleBlock.Unknown(
                        List.of(summaries.of(state.type()).updated(update))));
    }

    // PistonBaseBlock.isPushable
    public boolean immovable(BlockState state) {
        return state.hardness() == -1.0F && !state.type().equals(BlockType.MOVING_PISTON)
                || IMMOVABLE.contains(state.type());
    }

    public static boolean connects(BlockState state) {
        return CertainShape.connects(state);
    }

    // BlockBehaviour.canSurvive
    public boolean mayBreak(BlockState state) {
        return updatesShape(state) && !summaries.unchangedByUpdate(state);
    }

    // RedStoneOreBlock.attack
    public static boolean lightsWhenTouched(BlockState state) {
        return state.type().identifier().path().endsWith("redstone_ore")
                && Boolean.FALSE.equals(state.get(BlockProperty.LIT));
    }

    public static boolean isBed(BlockType type) {
        return type.identifier().path().endsWith("_bed");
    }

    public static boolean isShulkerBox(BlockType type) {
        return type.identifier().path().endsWith("shulker_box");
    }

    // LivingEntity.onClimbable goes by TrapDoorBlock, not by BlockTags.TRAPDOORS
    // TrapDoorBlock, DoorBlock and FenceGateBlock.useWithoutItem, which change the block at each click
    public static boolean opensByHand(BlockType type) {
        String name = type.identifier().path();
        boolean opens = name.endsWith("_trapdoor") || name.endsWith("_door") || name.endsWith("_fence_gate");
        return opens && !name.startsWith("iron_");
    }

    public static boolean isTrapdoor(BlockType type) {
        return type.identifier().path().endsWith("_trapdoor");
    }

    private static int count(BlockStates states) {
        int count = 0;
        while (states.byId(count) != null) {
            count++;
        }
        if (count >= Section.UNKNOWN) {
            throw new IllegalStateException("Too many block states: " + count);
        }
        return count;
    }

    // BlockBehaviour.updateShape: a full block only looks different, any other may break with its support
    public static boolean updatesShape(BlockState state) {
        BlockType type = state.type();
        String name = type.identifier().path();
        if (name.endsWith("concrete_powder") || type.equals(BlockType.POTENT_SULFUR)) {
            return true;
        }
        if (name.endsWith("_slab") || isTrapdoor(type) || NEVER_UPDATED.contains(type)) {
            return false;
        }
        Shape collision = state.collisionShape();
        return collision == null || !collision.equals(Shape.FULL_BLOCK);
    }

    private static int kindsOf(BlockState state, ReleaseBlocks blocks) {
        BlockType type = state.type();
        Shape shape = state.collisionShape();
        boolean collides = shape == null || !shape.isEmpty();
        return bit(BlockKind.COLLIDER, collides)
                | bit(BlockKind.SHAPED, collides && !Shape.FULL_BLOCK.equals(shape))
                | bit(BlockKind.FLUID, !state.fluidState().isEmpty())
                | bit(BlockKind.CLIMBABLE, blocks.climbable().contains(type) || isTrapdoor(type))
                | bit(BlockKind.STUCK, STUCK.contains(type))
                | bit(BlockKind.STICKY, type.equals(BlockType.SLIME_BLOCK) || type.equals(BlockType.HONEY_BLOCK))
                | bit(BlockKind.PISTON, type.equals(BlockType.PISTON) || type.equals(BlockType.STICKY_PISTON))
                | bit(BlockKind.LARGE, LARGE.contains(type))
                | bit(BlockKind.NETHER_PORTAL, type.equals(BlockType.NETHER_PORTAL))
                | bit(BlockKind.FACTOR, hasFactor(state))
                | bit(BlockKind.GEYSER, launches(state.get(BlockProperty.POTENT_SULFUR_STATE)));
    }

    private static int bit(BlockKind kind, boolean applies) {
        return applies ? kind.bit() : 0;
    }

    private static boolean hasFactor(BlockState state) {
        return state.friction() != 0.6F
                || state.speedFactor() != 1.0F
                || state.jumpFactor() != 1.0F
                || state.bounceRestitution() > 0.0F
                || isBed(state.type());
    }

    private static boolean launches(@Nullable PotentSulfurState state) {
        return PotentSulfurState.ERUPTING.equals(state) || PotentSulfurState.CONTINUOUS.equals(state);
    }
}
