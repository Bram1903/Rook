/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.entity;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.world.entity.data.EntityDataField;
import org.jspecify.annotations.Nullable;

import java.util.Set;

public final class Entity {
    public static final EntityDataField<Set<SharedFlag>> SHARED_FLAGS =
            EntityDataField.of("Entity.DATA_SHARED_FLAGS_ID", Set.class);
    public static final EntityDataField<Integer> AIR_SUPPLY =
            EntityDataField.of("Entity.DATA_AIR_SUPPLY_ID", Integer.class);
    public static final EntityDataField<@Nullable Text> CUSTOM_NAME =
            EntityDataField.of("Entity.DATA_CUSTOM_NAME", Text.class);
    public static final EntityDataField<Boolean> CUSTOM_NAME_VISIBLE =
            EntityDataField.of("Entity.DATA_CUSTOM_NAME_VISIBLE", Boolean.class);
    public static final EntityDataField<Boolean> SILENT = EntityDataField.of("Entity.DATA_SILENT", Boolean.class);
    public static final EntityDataField<Boolean> NO_GRAVITY =
            EntityDataField.of("Entity.DATA_NO_GRAVITY", Boolean.class);
    public static final EntityDataField<Pose> POSE = EntityDataField.of("Entity.DATA_POSE", Pose.class);
    public static final EntityDataField<Integer> TICKS_FROZEN =
            EntityDataField.of("Entity.DATA_TICKS_FROZEN", Integer.class);

    private Entity() {}
}
