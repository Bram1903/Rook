/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.predicate;

import ac.rook.protocol.world.item.component.DataComponentType;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class DataComponentExactPredicate {
    private static final DataComponentExactPredicate NONE = new DataComponentExactPredicate(Map.of());

    private final Map<DataComponentType<?>, Object> expected;

    private DataComponentExactPredicate(Map<DataComponentType<?>, Object> expected) {
        this.expected = Collections.unmodifiableMap(new LinkedHashMap<>(expected));
    }

    public static DataComponentExactPredicate of() {
        return NONE;
    }

    public static DataComponentExactPredicate of(Map<DataComponentType<?>, Object> expected) {
        return new DataComponentExactPredicate(expected);
    }

    public <T> @Nullable T get(DataComponentType<T> component) {
        @SuppressWarnings("unchecked")
        T value = (T) expected.get(component);
        return value;
    }

    public Collection<DataComponentType<?>> components() {
        return expected.keySet();
    }

    public <T> DataComponentExactPredicate with(DataComponentType<T> component, T value) {
        Map<DataComponentType<?>, Object> changed = new LinkedHashMap<>(expected);
        changed.put(Objects.requireNonNull(component), Objects.requireNonNull(value));
        return new DataComponentExactPredicate(changed);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof DataComponentExactPredicate that && that.expected.equals(expected);
    }

    @Override
    public int hashCode() {
        return expected.hashCode();
    }

    @Override
    public String toString() {
        return "DataComponentExactPredicate" + expected;
    }
}
