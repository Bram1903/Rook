/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.packed;

import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class PackedTags {
    private final Identifier registry;
    private final Map<Identifier, List<Integer>> tags;

    private PackedTags(Identifier registry, Map<Identifier, List<Integer>> tags) {
        Map<Identifier, List<Integer>> copied = new LinkedHashMap<>();
        for (Map.Entry<Identifier, List<Integer>> tag : tags.entrySet()) {
            copied.put(Objects.requireNonNull(tag.getKey()), List.copyOf(tag.getValue()));
        }

        this.registry = Objects.requireNonNull(registry);
        this.tags = Collections.unmodifiableMap(copied);
    }

    public static PackedTags of(Identifier registry, Map<Identifier, List<Integer>> tags) {
        return new PackedTags(registry, tags);
    }

    public Identifier registry() {
        return registry;
    }

    public Map<Identifier, List<Integer>> tags() {
        return tags;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof PackedTags packed && packed.registry.equals(registry) && packed.tags.equals(tags);
    }

    @Override
    public int hashCode() {
        return 31 * registry.hashCode() + tags.hashCode();
    }

    @Override
    public String toString() {
        return "PackedTags[registry=" + registry + ", tags=" + tags + "]";
    }
}
