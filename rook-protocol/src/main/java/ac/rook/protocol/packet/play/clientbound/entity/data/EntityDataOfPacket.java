/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.data;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.packed.PackedItemList;
import ac.rook.protocol.world.entity.data.value.FieldEntityData;
import ac.rook.protocol.world.entity.data.value.NoEntityData;
import ac.rook.protocol.world.entity.data.value.PackedEntityData;
import org.jspecify.annotations.Nullable;

public final class EntityDataOfPacket {
    private static final EntityData NONE = new NoEntityData();

    private @Nullable PackedEntityData last;

    public EntityData of(FieldValues values, NullableField<PackedItemList> field, @Nullable EntityType entityType) {
        if (entityType == null || !(values.fieldCodec(field) instanceof EntityDataFieldCodec codec)) {
            return NONE;
        }
        PackedEntityData stored = last;
        if (stored == null || stored.values() != values || !stored.entityType().equals(entityType)) {
            stored = new PackedEntityData(codec.codecs(), entityType, values, field);
            last = stored;
        }
        return stored;
    }

    public EntityData ofCreated(
            FieldValues values, NullableField<PackedItemList> field, @Nullable EntityType entityType) {
        return entityType == null ? NONE : new FieldEntityData(entityType, values, new NullableField<>(field.index()));
    }
}
