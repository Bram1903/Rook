/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.predicate;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public record StatePropertiesPredicate(List<PropertyMatcher> properties) {
    public StatePropertiesPredicate {
        properties = List.copyOf(properties);
    }

    @Override
    public String toString() {
        return "StatePropertiesPredicate" + properties;
    }

    public record PropertyMatcher(
            String name,
            boolean ranged,
            @Nullable String value,
            @Nullable String min,
            @Nullable String max) {
        public static PropertyMatcher exact(String name, String value) {
            return new PropertyMatcher(name, false, Objects.requireNonNull(value), null, null);
        }

        public static PropertyMatcher range(String name, @Nullable String min, @Nullable String max) {
            return new PropertyMatcher(name, true, null, min, max);
        }

        @Override
        public String toString() {
            return ranged ? name + " in [" + min + ", " + max + "]" : name + "=" + value;
        }
    }
}
