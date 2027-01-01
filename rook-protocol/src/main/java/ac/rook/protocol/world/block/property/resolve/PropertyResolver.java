/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.property.resolve;

import ac.rook.protocol.world.block.property.BlockProperty;
import ac.rook.protocol.world.block.property.PropertyValues;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PropertyResolver {
    private final List<BlockProperty<?>> all = List.of(
            BlockProperty.ACTIVE,
            BlockProperty.AGE,
            BlockProperty.ATTACHED,
            BlockProperty.ATTACHMENT,
            BlockProperty.AXIS,
            BlockProperty.BERRIES,
            BlockProperty.BITES,
            BlockProperty.BLOOM,
            BlockProperty.BOTTOM,
            BlockProperty.CAN_SUMMON,
            BlockProperty.CANDLES,
            BlockProperty.CHARGES,
            BlockProperty.CHEST_TYPE,
            BlockProperty.CONDITIONAL,
            BlockProperty.COPPER_GOLEM_POSE,
            BlockProperty.CRACKED,
            BlockProperty.CRAFTING,
            BlockProperty.CREAKING,
            BlockProperty.CREAKING_HEART_STATE,
            BlockProperty.DELAY,
            BlockProperty.DISARMED,
            BlockProperty.DISTANCE,
            BlockProperty.DOUBLE_BLOCK_HALF,
            BlockProperty.DOWN,
            BlockProperty.DRAG,
            BlockProperty.DUSTED,
            BlockProperty.EAST,
            BlockProperty.EAST_REDSTONE,
            BlockProperty.EAST_WALL,
            BlockProperty.EGGS,
            BlockProperty.ENABLED,
            BlockProperty.EXTENDED,
            BlockProperty.EYE,
            BlockProperty.FACE,
            BlockProperty.FACING,
            BlockProperty.FLOWER_AMOUNT,
            BlockProperty.HALF,
            BlockProperty.HANGING,
            BlockProperty.HAS_BOOK,
            BlockProperty.HAS_BOTTLE_0,
            BlockProperty.HAS_BOTTLE_1,
            BlockProperty.HAS_BOTTLE_2,
            BlockProperty.HAS_RECORD,
            BlockProperty.HATCH,
            BlockProperty.HINGE,
            BlockProperty.HONEY_LEVEL,
            BlockProperty.HYDRATION,
            BlockProperty.IN_WALL,
            BlockProperty.INSTRUMENT,
            BlockProperty.INVERTED,
            BlockProperty.LAYERS,
            BlockProperty.LEAVES,
            BlockProperty.LEVEL,
            BlockProperty.LIT,
            BlockProperty.LOCKED,
            BlockProperty.MODE_COMPARATOR,
            BlockProperty.MOISTURE,
            BlockProperty.NATURAL,
            BlockProperty.NORTH,
            BlockProperty.NORTH_REDSTONE,
            BlockProperty.NORTH_WALL,
            BlockProperty.NOTE,
            BlockProperty.OCCUPIED,
            BlockProperty.OMINOUS,
            BlockProperty.OPEN,
            BlockProperty.ORIENTATION,
            BlockProperty.PART,
            BlockProperty.PERSISTENT,
            BlockProperty.PICKLES,
            BlockProperty.PISTON_TYPE,
            BlockProperty.PLAYLIST_MODE,
            BlockProperty.POTENT_SULFUR_STATE,
            BlockProperty.POWER,
            BlockProperty.POWERED,
            BlockProperty.RAIL_SHAPE,
            BlockProperty.ROTATION,
            BlockProperty.SCULK_SENSOR_PHASE,
            BlockProperty.SEGMENT_AMOUNT,
            BlockProperty.SHORT,
            BlockProperty.SHRIEKING,
            BlockProperty.SIDE_CHAIN,
            BlockProperty.SIGNAL_FIRE,
            BlockProperty.SLAB_TYPE,
            BlockProperty.SLOT_0_OCCUPIED,
            BlockProperty.SLOT_1_OCCUPIED,
            BlockProperty.SLOT_2_OCCUPIED,
            BlockProperty.SLOT_3_OCCUPIED,
            BlockProperty.SLOT_4_OCCUPIED,
            BlockProperty.SLOT_5_OCCUPIED,
            BlockProperty.SNOWY,
            BlockProperty.SOUTH,
            BlockProperty.SOUTH_REDSTONE,
            BlockProperty.SOUTH_WALL,
            BlockProperty.STAGE,
            BlockProperty.STAIRS_SHAPE,
            BlockProperty.STRUCTUREBLOCK_MODE,
            BlockProperty.TEST_BLOCK_MODE,
            BlockProperty.THICKNESS,
            BlockProperty.TILT,
            BlockProperty.TIP,
            BlockProperty.TRIAL_SPAWNER_STATE,
            BlockProperty.TRIGGERED,
            BlockProperty.UNSTABLE,
            BlockProperty.UP,
            BlockProperty.VAULT_STATE,
            BlockProperty.VERTICAL_DIRECTION,
            BlockProperty.WATERLOGGED,
            BlockProperty.WEST,
            BlockProperty.WEST_REDSTONE,
            BlockProperty.WEST_WALL);
    private final PropertyValues values = new PropertyValues();
    private final Map<String, List<BlockProperty<?>>> byName;

    public PropertyResolver() {
        Map<String, List<BlockProperty<?>>> grouped = new HashMap<>();
        for (BlockProperty<?> property : all) {
            grouped.computeIfAbsent(property.name(), name -> new ArrayList<>()).add(property);
        }

        this.byName = Map.copyOf(grouped);
    }

    public @Nullable ResolvedProperty resolve(String name, List<String> names) {
        for (BlockProperty<?> property : byName.getOrDefault(name, List.of())) {
            List<Object> resolved = resolve(property, names);
            if (resolved != null) {
                return new ResolvedProperty(property, resolved);
            }
        }
        return null;
    }

    private @Nullable List<Object> resolve(BlockProperty<?> property, List<String> names) {
        List<Object> resolved = new ArrayList<>(names.size());
        for (String name : names) {
            Object value = values.value(property.type(), name);
            if (value == null) {
                return null;
            }
            resolved.add(value);
        }
        return List.copyOf(resolved);
    }
}
