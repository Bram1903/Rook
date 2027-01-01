/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.predicate;

import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.predicate.DataComponentExactPredicate;
import ac.rook.protocol.world.item.component.predicate.DataComponentPredicateType;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class DataComponentMatchers {
    private static final DataComponentMatchers ANY =
            new DataComponentMatchers(DataComponentExactPredicate.of(), Map.of(), Set.of());

    private final DataComponentExactPredicate exact;
    private final Map<DataComponentPredicateType, Tag> partial;
    private final Set<DataComponentType<?>> anyValue;

    private DataComponentMatchers(
            DataComponentExactPredicate exact,
            Map<DataComponentPredicateType, Tag> partial,
            Set<DataComponentType<?>> anyValue) {
        Map<DataComponentPredicateType, Tag> copied = new LinkedHashMap<>();
        for (Map.Entry<DataComponentPredicateType, Tag> entry : partial.entrySet()) {
            copied.put(Objects.requireNonNull(entry.getKey()), Objects.requireNonNull(entry.getValue()));
        }

        this.exact = Objects.requireNonNull(exact);
        this.partial = Collections.unmodifiableMap(copied);
        this.anyValue = Collections.unmodifiableSet(new LinkedHashSet<>(anyValue));
    }

    public static DataComponentMatchers of() {
        return ANY;
    }

    public DataComponentExactPredicate exact() {
        return exact;
    }

    public Map<DataComponentPredicateType, Tag> partial() {
        return partial;
    }

    public Set<DataComponentType<?>> anyValue() {
        return anyValue;
    }

    public DataComponentMatchers withExact(DataComponentExactPredicate exact) {
        return new DataComponentMatchers(exact, partial, anyValue);
    }

    public DataComponentMatchers withPartial(Map<DataComponentPredicateType, Tag> partial) {
        return new DataComponentMatchers(exact, partial, anyValue);
    }

    public DataComponentMatchers withAnyValue(Set<DataComponentType<?>> anyValue) {
        return new DataComponentMatchers(exact, partial, anyValue);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof DataComponentMatchers that
                && that.exact.equals(exact)
                && that.partial.equals(partial)
                && that.anyValue.equals(anyValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(exact, partial, anyValue);
    }

    @Override
    public String toString() {
        return "DataComponentMatchers[exact=" + exact + ", partial=" + partial + ", anyValue=" + anyValue + "]";
    }
}
