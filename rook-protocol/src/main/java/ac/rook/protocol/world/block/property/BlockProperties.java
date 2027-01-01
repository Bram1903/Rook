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

public interface BlockProperties {
    BlockProperty<Boolean> ACTIVE = new BlockProperty<>("active", Boolean.class);
    BlockProperty<Integer> AGE = new BlockProperty<>("age", Integer.class);
    BlockProperty<Boolean> ATTACHED = new BlockProperty<>("attached", Boolean.class);
    BlockProperty<BellAttachType> ATTACHMENT = new BlockProperty<>("attachment", BellAttachType.class);
    BlockProperty<Axis> AXIS = new BlockProperty<>("axis", Axis.class);
    BlockProperty<Boolean> BERRIES = new BlockProperty<>("berries", Boolean.class);
    BlockProperty<Integer> BITES = new BlockProperty<>("bites", Integer.class);
    BlockProperty<Boolean> BLOOM = new BlockProperty<>("bloom", Boolean.class);
    BlockProperty<Boolean> BOTTOM = new BlockProperty<>("bottom", Boolean.class);
    BlockProperty<Boolean> CAN_SUMMON = new BlockProperty<>("can_summon", Boolean.class);
    BlockProperty<Integer> CANDLES = new BlockProperty<>("candles", Integer.class);
    BlockProperty<Integer> CHARGES = new BlockProperty<>("charges", Integer.class);
    BlockProperty<ChestType> CHEST_TYPE = new BlockProperty<>("type", ChestType.class);
    BlockProperty<Boolean> CONDITIONAL = new BlockProperty<>("conditional", Boolean.class);
    BlockProperty<CopperGolemStatuePose> COPPER_GOLEM_POSE =
            new BlockProperty<>("copper_golem_pose", CopperGolemStatuePose.class);
    BlockProperty<Boolean> CRACKED = new BlockProperty<>("cracked", Boolean.class);
    BlockProperty<Boolean> CRAFTING = new BlockProperty<>("crafting", Boolean.class);
    BlockProperty<CreakingHeartState> CREAKING = new BlockProperty<>("creaking", CreakingHeartState.class);
    BlockProperty<CreakingHeartState> CREAKING_HEART_STATE =
            new BlockProperty<>("creaking_heart_state", CreakingHeartState.class);
    BlockProperty<Integer> DELAY = new BlockProperty<>("delay", Integer.class);
    BlockProperty<Boolean> DISARMED = new BlockProperty<>("disarmed", Boolean.class);
    BlockProperty<Integer> DISTANCE = new BlockProperty<>("distance", Integer.class);
    BlockProperty<DoubleBlockHalf> DOUBLE_BLOCK_HALF = new BlockProperty<>("half", DoubleBlockHalf.class);
    BlockProperty<Boolean> DOWN = new BlockProperty<>("down", Boolean.class);
    BlockProperty<Boolean> DRAG = new BlockProperty<>("drag", Boolean.class);
    BlockProperty<Integer> DUSTED = new BlockProperty<>("dusted", Integer.class);
    BlockProperty<Boolean> EAST = new BlockProperty<>("east", Boolean.class);
    BlockProperty<RedstoneSide> EAST_REDSTONE = new BlockProperty<>("east", RedstoneSide.class);
    BlockProperty<WallSide> EAST_WALL = new BlockProperty<>("east", WallSide.class);
    BlockProperty<Integer> EGGS = new BlockProperty<>("eggs", Integer.class);
    BlockProperty<Boolean> ENABLED = new BlockProperty<>("enabled", Boolean.class);
    BlockProperty<Boolean> EXTENDED = new BlockProperty<>("extended", Boolean.class);
    BlockProperty<Boolean> EYE = new BlockProperty<>("eye", Boolean.class);
    BlockProperty<AttachFace> FACE = new BlockProperty<>("face", AttachFace.class);
    BlockProperty<Direction> FACING = new BlockProperty<>("facing", Direction.class);
    BlockProperty<Integer> FLOWER_AMOUNT = new BlockProperty<>("flower_amount", Integer.class);
    BlockProperty<Half> HALF = new BlockProperty<>("half", Half.class);
    BlockProperty<Boolean> HANGING = new BlockProperty<>("hanging", Boolean.class);
    BlockProperty<Boolean> HAS_BOOK = new BlockProperty<>("has_book", Boolean.class);
    BlockProperty<Boolean> HAS_BOTTLE_0 = new BlockProperty<>("has_bottle_0", Boolean.class);
    BlockProperty<Boolean> HAS_BOTTLE_1 = new BlockProperty<>("has_bottle_1", Boolean.class);
    BlockProperty<Boolean> HAS_BOTTLE_2 = new BlockProperty<>("has_bottle_2", Boolean.class);
    BlockProperty<Boolean> HAS_RECORD = new BlockProperty<>("has_record", Boolean.class);
    BlockProperty<Integer> HATCH = new BlockProperty<>("hatch", Integer.class);
    BlockProperty<DoorHingeSide> HINGE = new BlockProperty<>("hinge", DoorHingeSide.class);
    BlockProperty<Integer> HONEY_LEVEL = new BlockProperty<>("honey_level", Integer.class);
    BlockProperty<Integer> HYDRATION = new BlockProperty<>("hydration", Integer.class);
    BlockProperty<Boolean> IN_WALL = new BlockProperty<>("in_wall", Boolean.class);
    BlockProperty<NoteBlockInstrument> INSTRUMENT = new BlockProperty<>("instrument", NoteBlockInstrument.class);
    BlockProperty<Boolean> INVERTED = new BlockProperty<>("inverted", Boolean.class);
    BlockProperty<Integer> LAYERS = new BlockProperty<>("layers", Integer.class);
    BlockProperty<BambooLeaves> LEAVES = new BlockProperty<>("leaves", BambooLeaves.class);
    BlockProperty<Integer> LEVEL = new BlockProperty<>("level", Integer.class);
    BlockProperty<Boolean> LIT = new BlockProperty<>("lit", Boolean.class);
    BlockProperty<Boolean> LOCKED = new BlockProperty<>("locked", Boolean.class);
    BlockProperty<ComparatorMode> MODE_COMPARATOR = new BlockProperty<>("mode", ComparatorMode.class);
    BlockProperty<Integer> MOISTURE = new BlockProperty<>("moisture", Integer.class);
    BlockProperty<Boolean> NATURAL = new BlockProperty<>("natural", Boolean.class);
    BlockProperty<Boolean> NORTH = new BlockProperty<>("north", Boolean.class);
    BlockProperty<RedstoneSide> NORTH_REDSTONE = new BlockProperty<>("north", RedstoneSide.class);
    BlockProperty<WallSide> NORTH_WALL = new BlockProperty<>("north", WallSide.class);
    BlockProperty<Integer> NOTE = new BlockProperty<>("note", Integer.class);
    BlockProperty<Boolean> OCCUPIED = new BlockProperty<>("occupied", Boolean.class);
    BlockProperty<Boolean> OMINOUS = new BlockProperty<>("ominous", Boolean.class);
    BlockProperty<Boolean> OPEN = new BlockProperty<>("open", Boolean.class);
    BlockProperty<FrontAndTop> ORIENTATION = new BlockProperty<>("orientation", FrontAndTop.class);
    BlockProperty<BedPart> PART = new BlockProperty<>("part", BedPart.class);
    BlockProperty<Boolean> PERSISTENT = new BlockProperty<>("persistent", Boolean.class);
    BlockProperty<Integer> PICKLES = new BlockProperty<>("pickles", Integer.class);
    BlockProperty<PistonType> PISTON_TYPE = new BlockProperty<>("type", PistonType.class);
    BlockProperty<Boolean> PLAYLIST_MODE = new BlockProperty<>("playlist_mode", Boolean.class);
    BlockProperty<PotentSulfurState> POTENT_SULFUR_STATE =
            new BlockProperty<>("potent_sulfur_state", PotentSulfurState.class);
    BlockProperty<Integer> POWER = new BlockProperty<>("power", Integer.class);
    BlockProperty<Boolean> POWERED = new BlockProperty<>("powered", Boolean.class);
    BlockProperty<RailShape> RAIL_SHAPE = new BlockProperty<>("shape", RailShape.class);
    BlockProperty<Integer> ROTATION = new BlockProperty<>("rotation", Integer.class);
    BlockProperty<SculkSensorPhase> SCULK_SENSOR_PHASE =
            new BlockProperty<>("sculk_sensor_phase", SculkSensorPhase.class);
    BlockProperty<Integer> SEGMENT_AMOUNT = new BlockProperty<>("segment_amount", Integer.class);
    BlockProperty<Boolean> SHORT = new BlockProperty<>("short", Boolean.class);
    BlockProperty<Boolean> SHRIEKING = new BlockProperty<>("shrieking", Boolean.class);
    BlockProperty<SideChainPart> SIDE_CHAIN = new BlockProperty<>("side_chain", SideChainPart.class);
    BlockProperty<Boolean> SIGNAL_FIRE = new BlockProperty<>("signal_fire", Boolean.class);
    BlockProperty<SlabType> SLAB_TYPE = new BlockProperty<>("type", SlabType.class);
    BlockProperty<Boolean> SLOT_0_OCCUPIED = new BlockProperty<>("slot_0_occupied", Boolean.class);
    BlockProperty<Boolean> SLOT_1_OCCUPIED = new BlockProperty<>("slot_1_occupied", Boolean.class);
    BlockProperty<Boolean> SLOT_2_OCCUPIED = new BlockProperty<>("slot_2_occupied", Boolean.class);
    BlockProperty<Boolean> SLOT_3_OCCUPIED = new BlockProperty<>("slot_3_occupied", Boolean.class);
    BlockProperty<Boolean> SLOT_4_OCCUPIED = new BlockProperty<>("slot_4_occupied", Boolean.class);
    BlockProperty<Boolean> SLOT_5_OCCUPIED = new BlockProperty<>("slot_5_occupied", Boolean.class);
    BlockProperty<Boolean> SNOWY = new BlockProperty<>("snowy", Boolean.class);
    BlockProperty<Boolean> SOUTH = new BlockProperty<>("south", Boolean.class);
    BlockProperty<RedstoneSide> SOUTH_REDSTONE = new BlockProperty<>("south", RedstoneSide.class);
    BlockProperty<WallSide> SOUTH_WALL = new BlockProperty<>("south", WallSide.class);
    BlockProperty<Integer> STAGE = new BlockProperty<>("stage", Integer.class);
    BlockProperty<StairsShape> STAIRS_SHAPE = new BlockProperty<>("shape", StairsShape.class);
    BlockProperty<StructureMode> STRUCTUREBLOCK_MODE = new BlockProperty<>("mode", StructureMode.class);
    BlockProperty<TestBlockMode> TEST_BLOCK_MODE = new BlockProperty<>("mode", TestBlockMode.class);
    BlockProperty<SpeleothemThickness> THICKNESS = new BlockProperty<>("thickness", SpeleothemThickness.class);
    BlockProperty<Tilt> TILT = new BlockProperty<>("tilt", Tilt.class);
    BlockProperty<Boolean> TIP = new BlockProperty<>("tip", Boolean.class);
    BlockProperty<TrialSpawnerState> TRIAL_SPAWNER_STATE =
            new BlockProperty<>("trial_spawner_state", TrialSpawnerState.class);
    BlockProperty<Boolean> TRIGGERED = new BlockProperty<>("triggered", Boolean.class);
    BlockProperty<Boolean> UNSTABLE = new BlockProperty<>("unstable", Boolean.class);
    BlockProperty<Boolean> UP = new BlockProperty<>("up", Boolean.class);
    BlockProperty<VaultState> VAULT_STATE = new BlockProperty<>("vault_state", VaultState.class);
    BlockProperty<Direction> VERTICAL_DIRECTION = new BlockProperty<>("vertical_direction", Direction.class);
    BlockProperty<Boolean> WATERLOGGED = new BlockProperty<>("waterlogged", Boolean.class);
    BlockProperty<Boolean> WEST = new BlockProperty<>("west", Boolean.class);
    BlockProperty<RedstoneSide> WEST_REDSTONE = new BlockProperty<>("west", RedstoneSide.class);
    BlockProperty<WallSide> WEST_WALL = new BlockProperty<>("west", WallSide.class);
}
