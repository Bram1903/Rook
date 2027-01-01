/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.holder;

import ac.rook.protocol.registry.RegistryEntry;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public record Holder<E extends RegistryEntry, D>(
        @Nullable E entry, @Nullable D definition) {
    public static <E extends RegistryEntry, D> Holder<E, D> reference(E entry) {
        return new Holder<>(Objects.requireNonNull(entry), null);
    }

    public static <E extends RegistryEntry, D> Holder<E, D> direct(D definition) {
        return new Holder<>(null, Objects.requireNonNull(definition));
    }

    @Override
    public String toString() {
        return entry != null ? "Holder[" + entry + "]" : "Holder[" + definition + "]";
    }
}
