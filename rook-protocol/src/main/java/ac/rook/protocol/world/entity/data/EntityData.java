/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data;

import org.jspecify.annotations.Nullable;

public interface EntityData {
    <T extends @Nullable Object> @Nullable T get(EntityDataField<T> field);

    float getFloatOr(EntityDataField<Float> field, float fallback);

    int getIntOr(EntityDataField<Integer> field, int fallback);

    boolean has(EntityDataField<?> field);

    <T extends @Nullable Object> void set(EntityDataField<T> field, T value);

    void remove(EntityDataField<?> field);
}
