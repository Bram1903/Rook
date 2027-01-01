/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt.tag;

import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class CompoundTag implements Tag {
    private static final CompoundTag EMPTY = new CompoundTag(Map.of());

    private final Map<String, Tag> entries;
    private final Set<String> names;

    private CompoundTag(Map<String, Tag> entries) {
        this.entries = entries;
        this.names = Collections.unmodifiableSet(entries.keySet());
    }

    public static Builder builder() {
        return new Builder();
    }

    public @Nullable Tag get(String name) {
        return entries.get(name);
    }

    public boolean contains(String name) {
        return entries.containsKey(name);
    }

    public Set<String> names() {
        return names;
    }

    public int size() {
        return entries.size();
    }

    public @Nullable String string(String name) {
        return entries.get(name) instanceof StringTag(String value) ? value : null;
    }

    public @Nullable NumericTag number(String name) {
        return entries.get(name) instanceof NumericTag number ? number : null;
    }

    public @Nullable ListTag list(String name) {
        return entries.get(name) instanceof ListTag list ? list : null;
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof CompoundTag compound && compound.entries.equals(entries);
    }

    @Override
    public int hashCode() {
        return entries.hashCode();
    }

    @Override
    public String toString() {
        return entries.toString();
    }

    public static final class Builder {
        private @Nullable Map<String, Tag> entries = new LinkedHashMap<>();

        private Builder() {}

        public Builder put(String name, Tag tag) {
            open().put(name, tag);
            return this;
        }

        public Builder putAll(CompoundTag tag) {
            open().putAll(tag.entries);
            return this;
        }

        public CompoundTag build() {
            Map<String, Tag> built = open();
            entries = null;
            return built.isEmpty() ? EMPTY : new CompoundTag(built);
        }

        private Map<String, Tag> open() {
            Map<String, Tag> open = entries;
            if (open == null) {
                throw new IllegalStateException("Cannot use a compound builder after build");
            }
            return open;
        }
    }
}
