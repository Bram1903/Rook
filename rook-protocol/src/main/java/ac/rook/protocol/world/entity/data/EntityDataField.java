/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

@SuppressWarnings("UnusedTypeParameter")
public final class EntityDataField<T extends @Nullable Object> {
    private final String name;
    private final Class<?> type;

    private EntityDataField(String name, Class<?> type) {
        this.name = Objects.requireNonNull(name);
        this.type = Objects.requireNonNull(type);
    }

    public static <T extends @Nullable Object> EntityDataField<T> of(String name, Class<? super @NonNull T> type) {
        return new EntityDataField<>(name, type);
    }

    public String name() {
        return name;
    }

    public Class<?> type() {
        return type;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof EntityDataField<?> field && field.name.equals(name) && field.type == type;
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
