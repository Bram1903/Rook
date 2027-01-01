/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.value;

import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.EntityDataField;
import org.jspecify.annotations.Nullable;

public final class NoEntityData implements EntityData {
    @Override
    public <T extends @Nullable Object> @Nullable T get(EntityDataField<T> field) {
        return null;
    }

    @Override
    public float getFloatOr(EntityDataField<Float> field, float fallback) {
        return fallback;
    }

    @Override
    public int getIntOr(EntityDataField<Integer> field, int fallback) {
        return fallback;
    }

    @Override
    public boolean has(EntityDataField<?> field) {
        return false;
    }

    @Override
    public <T extends @Nullable Object> void set(EntityDataField<T> field, T value) {}

    @Override
    public void remove(EntityDataField<?> field) {}
}
