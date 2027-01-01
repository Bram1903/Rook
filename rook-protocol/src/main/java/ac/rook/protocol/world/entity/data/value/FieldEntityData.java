/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.value;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.data.value.CreatedEntityData.Write;
import org.jspecify.annotations.Nullable;

public final class FieldEntityData implements EntityData {
    private final EntityType entityType;
    private final FieldValues values;
    private final NullableField<CreatedEntityData> field;

    public FieldEntityData(EntityType entityType, FieldValues values, NullableField<CreatedEntityData> field) {
        this.entityType = entityType;
        this.values = values;
        this.field = field;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends @Nullable Object> @Nullable T get(EntityDataField<T> field) {
        Write last = last(field);
        return last == null ? null : (T) last.value();
    }

    @Override
    public float getFloatOr(EntityDataField<Float> field, float fallback) {
        Float value = get(field);
        return value == null ? fallback : value;
    }

    @Override
    public int getIntOr(EntityDataField<Integer> field, int fallback) {
        Integer value = get(field);
        return value == null ? fallback : value;
    }

    @Override
    public boolean has(EntityDataField<?> field) {
        Write last = last(field);
        return last != null && last.present();
    }

    @Override
    public <T extends @Nullable Object> void set(EntityDataField<T> field, T value) {
        values.set(this.field, stored().with(new Write(entityType, field, value, true)));
    }

    @Override
    public void remove(EntityDataField<?> field) {
        values.set(this.field, stored().with(new Write(entityType, field, null, false)));
    }

    private @Nullable Write last(EntityDataField<?> field) {
        return stored().last(field);
    }

    private CreatedEntityData stored() {
        return values.objectOrNull(field.index()) instanceof CreatedEntityData stored
                ? stored
                : CreatedEntityData.EMPTY;
    }
}
