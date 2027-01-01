/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.value;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.UnwritableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.data.packed.PackedItemList;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public record CreatedEntityData(List<Write> writes) {

    public static final CreatedEntityData EMPTY = new CreatedEntityData(List.of());

    public CreatedEntityData {
        writes = List.copyOf(writes);
    }

    public CreatedEntityData with(Write write) {
        List<Write> changed = new ArrayList<>(writes);
        changed.removeIf(earlier -> earlier.field().equals(write.field()));
        changed.add(write);
        return new CreatedEntityData(changed);
    }

    public @Nullable Write last(EntityDataField<?> field) {
        for (Write write : writes) {
            if (write.field().equals(field)) {
                return write;
            }
        }
        return null;
    }

    public PackedItemList written(EntityDataCodecs codecs, FieldValues values, int field) {
        FieldValues scratch = FieldValues.created(values.type(), values.layout());
        NullableField<PackedItemList> items = new NullableField<>(field);
        for (Write write : writes) {
            try {
                write.apply(new PackedEntityData(codecs, write.entityType(), scratch, items));
            } catch (IllegalArgumentException thrown) {
                throw new UnwritableField(field, "entity data field " + write.field(), thrown);
            }
        }
        PackedItemList written = scratch.nullableAt(items);
        return written == null ? PackedItemList.EMPTY : written;
    }

    public record Write(
            EntityType entityType,
            EntityDataField<?> field,
            @Nullable Object value,
            boolean present) {

        @SuppressWarnings("unchecked")
        private void apply(EntityData data) {
            if (present) {
                data.set((EntityDataField<@Nullable Object>) field, value);
            } else {
                data.remove(field);
            }
        }
    }
}
