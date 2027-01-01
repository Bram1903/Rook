/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.holder;

import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.tag.TagKey;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

public record HolderSet<E extends RegistryEntry>(@Nullable TagKey<E> tag, List<E> entries) {
    public HolderSet {
        entries = List.copyOf(entries);
    }

    public static <E extends RegistryEntry> HolderSet<E> of(TagKey<E> tag) {
        return new HolderSet<>(Objects.requireNonNull(tag), List.of());
    }

    public static <E extends RegistryEntry> HolderSet<E> of(List<E> entries) {
        return new HolderSet<>(null, entries);
    }

    @Override
    public String toString() {
        return tag != null ? "HolderSet[#" + tag.identifier() + "]" : "HolderSet" + entries;
    }
}
