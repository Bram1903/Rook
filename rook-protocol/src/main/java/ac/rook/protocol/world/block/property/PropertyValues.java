/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.property;

import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.world.block.property.redstone.ComparatorMode;
import ac.rook.protocol.world.block.property.redstone.NoteBlockInstrument;
import ac.rook.protocol.world.block.property.redstone.PistonType;
import ac.rook.protocol.world.block.property.redstone.RedstoneSide;
import ac.rook.protocol.world.block.property.redstone.SculkSensorPhase;
import ac.rook.protocol.world.block.property.redstone.Tilt;
import ac.rook.protocol.world.block.property.shape.AttachFace;
import ac.rook.protocol.world.block.property.shape.BambooLeaves;
import ac.rook.protocol.world.block.property.shape.BedPart;
import ac.rook.protocol.world.block.property.shape.BellAttachType;
import ac.rook.protocol.world.block.property.shape.ChestType;
import ac.rook.protocol.world.block.property.shape.DoorHingeSide;
import ac.rook.protocol.world.block.property.shape.DoubleBlockHalf;
import ac.rook.protocol.world.block.property.shape.FrontAndTop;
import ac.rook.protocol.world.block.property.shape.Half;
import ac.rook.protocol.world.block.property.shape.RailShape;
import ac.rook.protocol.world.block.property.shape.SideChainPart;
import ac.rook.protocol.world.block.property.shape.SlabType;
import ac.rook.protocol.world.block.property.shape.SpeleothemThickness;
import ac.rook.protocol.world.block.property.shape.StairsShape;
import ac.rook.protocol.world.block.property.shape.WallSide;
import ac.rook.protocol.world.block.property.state.CopperGolemStatuePose;
import ac.rook.protocol.world.block.property.state.CreakingHeartState;
import ac.rook.protocol.world.block.property.state.PotentSulfurState;
import ac.rook.protocol.world.block.property.state.StructureMode;
import ac.rook.protocol.world.block.property.state.TestBlockMode;
import ac.rook.protocol.world.block.property.state.TrialSpawnerState;
import ac.rook.protocol.world.block.property.state.VaultState;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

public final class PropertyValues {
    private final Map<Class<?>, Map<String, Object>> byType = new HashMap<>();

    public PropertyValues() {
        add(Boolean.class, String::valueOf, List.of(Boolean.TRUE, Boolean.FALSE));
        add(Direction.class, direction -> direction.name().toLowerCase(Locale.ROOT), List.of(Direction.values()));
        add(Axis.class, axis -> axis.name().toLowerCase(Locale.ROOT), List.of(Axis.values()));
        add(AttachFace.class, AttachFace::toString, List.of(AttachFace.FLOOR, AttachFace.WALL, AttachFace.CEILING));
        add(
                BambooLeaves.class,
                BambooLeaves::toString,
                List.of(BambooLeaves.NONE, BambooLeaves.SMALL, BambooLeaves.LARGE));
        add(BedPart.class, BedPart::toString, List.of(BedPart.HEAD, BedPart.FOOT));
        add(
                BellAttachType.class,
                BellAttachType::toString,
                List.of(
                        BellAttachType.FLOOR,
                        BellAttachType.CEILING,
                        BellAttachType.SINGLE_WALL,
                        BellAttachType.DOUBLE_WALL));
        add(ChestType.class, ChestType::toString, List.of(ChestType.SINGLE, ChestType.LEFT, ChestType.RIGHT));
        add(ComparatorMode.class, ComparatorMode::toString, List.of(ComparatorMode.COMPARE, ComparatorMode.SUBTRACT));
        add(
                CopperGolemStatuePose.class,
                CopperGolemStatuePose::toString,
                List.of(
                        CopperGolemStatuePose.STANDING,
                        CopperGolemStatuePose.SITTING,
                        CopperGolemStatuePose.RUNNING,
                        CopperGolemStatuePose.STAR));
        add(
                CreakingHeartState.class,
                CreakingHeartState::toString,
                List.of(
                        CreakingHeartState.UPROOTED,
                        CreakingHeartState.DORMANT,
                        CreakingHeartState.AWAKE,
                        CreakingHeartState.DISABLED,
                        CreakingHeartState.ACTIVE));
        add(DoorHingeSide.class, DoorHingeSide::toString, List.of(DoorHingeSide.LEFT, DoorHingeSide.RIGHT));
        add(DoubleBlockHalf.class, DoubleBlockHalf::toString, List.of(DoubleBlockHalf.UPPER, DoubleBlockHalf.LOWER));
        add(
                FrontAndTop.class,
                FrontAndTop::toString,
                List.of(
                        FrontAndTop.DOWN_EAST,
                        FrontAndTop.DOWN_NORTH,
                        FrontAndTop.DOWN_SOUTH,
                        FrontAndTop.DOWN_WEST,
                        FrontAndTop.UP_EAST,
                        FrontAndTop.UP_NORTH,
                        FrontAndTop.UP_SOUTH,
                        FrontAndTop.UP_WEST,
                        FrontAndTop.WEST_UP,
                        FrontAndTop.EAST_UP,
                        FrontAndTop.NORTH_UP,
                        FrontAndTop.SOUTH_UP));
        add(Half.class, Half::toString, List.of(Half.TOP, Half.BOTTOM));
        add(
                NoteBlockInstrument.class,
                NoteBlockInstrument::name,
                List.of(
                        NoteBlockInstrument.HARP,
                        NoteBlockInstrument.BASEDRUM,
                        NoteBlockInstrument.SNARE,
                        NoteBlockInstrument.HAT,
                        NoteBlockInstrument.BASS,
                        NoteBlockInstrument.FLUTE,
                        NoteBlockInstrument.BELL,
                        NoteBlockInstrument.GUITAR,
                        NoteBlockInstrument.CHIME,
                        NoteBlockInstrument.XYLOPHONE,
                        NoteBlockInstrument.IRON_XYLOPHONE,
                        NoteBlockInstrument.COW_BELL,
                        NoteBlockInstrument.DIDGERIDOO,
                        NoteBlockInstrument.BIT,
                        NoteBlockInstrument.BANJO,
                        NoteBlockInstrument.PLING,
                        NoteBlockInstrument.TRUMPET,
                        NoteBlockInstrument.TRUMPET_EXPOSED,
                        NoteBlockInstrument.TRUMPET_OXIDIZED,
                        NoteBlockInstrument.TRUMPET_WEATHERED,
                        NoteBlockInstrument.ZOMBIE,
                        NoteBlockInstrument.SKELETON,
                        NoteBlockInstrument.CREEPER,
                        NoteBlockInstrument.DRAGON,
                        NoteBlockInstrument.WITHER_SKELETON,
                        NoteBlockInstrument.PIGLIN,
                        NoteBlockInstrument.CUSTOM_HEAD));
        add(PistonType.class, PistonType::toString, List.of(PistonType.DEFAULT, PistonType.STICKY));
        add(
                PotentSulfurState.class,
                PotentSulfurState::toString,
                List.of(
                        PotentSulfurState.DRY,
                        PotentSulfurState.WET,
                        PotentSulfurState.DORMANT,
                        PotentSulfurState.ERUPTING,
                        PotentSulfurState.CONTINUOUS));
        add(
                RailShape.class,
                RailShape::toString,
                List.of(
                        RailShape.NORTH_SOUTH,
                        RailShape.EAST_WEST,
                        RailShape.ASCENDING_EAST,
                        RailShape.ASCENDING_WEST,
                        RailShape.ASCENDING_NORTH,
                        RailShape.ASCENDING_SOUTH,
                        RailShape.SOUTH_EAST,
                        RailShape.SOUTH_WEST,
                        RailShape.NORTH_WEST,
                        RailShape.NORTH_EAST));
        add(RedstoneSide.class, RedstoneSide::toString, List.of(RedstoneSide.UP, RedstoneSide.SIDE, RedstoneSide.NONE));
        add(
                SculkSensorPhase.class,
                SculkSensorPhase::toString,
                List.of(SculkSensorPhase.INACTIVE, SculkSensorPhase.ACTIVE, SculkSensorPhase.COOLDOWN));
        add(
                SideChainPart.class,
                SideChainPart::toString,
                List.of(SideChainPart.UNCONNECTED, SideChainPart.RIGHT, SideChainPart.CENTER, SideChainPart.LEFT));
        add(SlabType.class, SlabType::toString, List.of(SlabType.TOP, SlabType.BOTTOM, SlabType.DOUBLE));
        add(
                SpeleothemThickness.class,
                SpeleothemThickness::toString,
                List.of(
                        SpeleothemThickness.TIP_MERGE,
                        SpeleothemThickness.TIP,
                        SpeleothemThickness.FRUSTUM,
                        SpeleothemThickness.MIDDLE,
                        SpeleothemThickness.BASE));
        add(
                StairsShape.class,
                StairsShape::toString,
                List.of(
                        StairsShape.STRAIGHT,
                        StairsShape.INNER_LEFT,
                        StairsShape.INNER_RIGHT,
                        StairsShape.OUTER_LEFT,
                        StairsShape.OUTER_RIGHT));
        add(
                StructureMode.class,
                StructureMode::toString,
                List.of(StructureMode.SAVE, StructureMode.LOAD, StructureMode.CORNER, StructureMode.DATA));
        add(
                TestBlockMode.class,
                TestBlockMode::toString,
                List.of(TestBlockMode.START, TestBlockMode.LOG, TestBlockMode.FAIL, TestBlockMode.ACCEPT));
        add(Tilt.class, Tilt::toString, List.of(Tilt.NONE, Tilt.UNSTABLE, Tilt.PARTIAL, Tilt.FULL));
        add(
                TrialSpawnerState.class,
                TrialSpawnerState::toString,
                List.of(
                        TrialSpawnerState.INACTIVE,
                        TrialSpawnerState.WAITING_FOR_PLAYERS,
                        TrialSpawnerState.ACTIVE,
                        TrialSpawnerState.WAITING_FOR_REWARD_EJECTION,
                        TrialSpawnerState.EJECTING_REWARD,
                        TrialSpawnerState.COOLDOWN));
        add(
                VaultState.class,
                VaultState::toString,
                List.of(VaultState.INACTIVE, VaultState.ACTIVE, VaultState.UNLOCKING, VaultState.EJECTING));
        add(WallSide.class, WallSide::toString, List.of(WallSide.NONE, WallSide.LOW, WallSide.TALL));
    }

    private <T> void add(Class<T> type, Function<T, String> name, List<T> values) {
        Map<String, Object> byName = HashMap.newHashMap(values.size());
        for (T value : values) {
            byName.put(name.apply(value), value);
        }
        byType.put(type, Map.copyOf(byName));
    }

    public @Nullable Object value(Class<?> type, String name) {
        if (type == Integer.class) {
            return integer(name);
        }
        Map<String, Object> byName = byType.get(type);
        return byName == null ? null : byName.get(name);
    }

    private static @Nullable Integer integer(String name) {
        if (name.isEmpty() || name.length() > 9) {
            return null;
        }
        for (int index = 0; index < name.length(); index++) {
            if (name.charAt(index) < '0' || name.charAt(index) > '9') {
                return null;
            }
        }
        return Integer.valueOf(name);
    }
}
