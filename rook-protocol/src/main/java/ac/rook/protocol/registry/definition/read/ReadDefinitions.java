/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.definition.read;

import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.definition.DefinitionKey;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;

public final class ReadDefinitions {
    private static final Object UNREADABLE = new Object();

    private final RegistryKey<?> registry;
    private final DefinitionReaders readers;
    private final int ids;
    private final Map<DefinitionKey<?, ?>, AtomicReferenceArray<@Nullable Object>> byKey = new ConcurrentHashMap<>();

    ReadDefinitions(RegistryKey<?> registry, int ids, DefinitionReaders readers) {
        this.registry = registry;
        this.readers = readers;
        this.ids = ids;
    }

    public <E extends RegistryEntry, D> @Nullable D definition(
            int id, E entry, DefinitionKey<E, D> key, Registry<E> entries) {
        if (!key.registry().equals(registry)) {
            return null;
        }
        if (id < 0 || id >= ids) {
            return null;
        }
        AtomicReferenceArray<@Nullable Object> byId = byKey.get(key);
        if (byId == null) {
            byId = byKey.computeIfAbsent(key, definitionKey -> new AtomicReferenceArray<>(ids));
        }
        Object known = byId.get(id);
        if (known == null) {
            Tag tag = entries.data(entry);
            D read = tag == null ? null : readers.read(key, tag);
            boolean first = byId.compareAndSet(id, null, read == null ? UNREADABLE : read);
            if (first && read == null && tag != null) {
                readers.logUnreadable(key, entry);
            }
            known = byId.get(id);
        }
        if (known == UNREADABLE) {
            return null;
        }
        @SuppressWarnings("unchecked")
        D definition = (D) known;
        return definition;
    }
}
