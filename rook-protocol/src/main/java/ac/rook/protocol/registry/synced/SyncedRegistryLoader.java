/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.synced;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.definition.read.DefinitionReaders;
import ac.rook.protocol.registry.entry.RegistryEntries;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedRegistryEntry;
import ac.rook.protocol.registry.packed.PackedTags;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SyncedRegistryLoader {
    private final Map<Identifier, RegistryEntries<?>> typed;
    private final Map<RegistryKey<?>, Registry<?>> shipped;
    private final DefinitionReaders readers;

    public SyncedRegistryLoader(
            List<RegistryEntries<?>> entries, Map<RegistryKey<?>, Registry<?>> shipped, DefinitionReaders readers) {
        Map<Identifier, RegistryEntries<?>> byIdentifier = HashMap.newHashMap(entries.size());
        for (RegistryEntries<?> registry : entries) {
            byIdentifier.put(registry.key().identifier(), registry);
        }

        this.typed = Map.copyOf(byIdentifier);
        this.shipped = shipped;
        this.readers = readers;
    }

    public Map<RegistryKey<?>, Registry<?>> shipped() {
        return shipped;
    }

    // a registry sent in two parts is joined and tags sent twice keep the last, as vanilla's client collects them
    public Map<RegistryKey<?>, Registry<?>> apply(
            Map<RegistryKey<?>, Registry<?>> before, List<PackedRegistry> registries, List<PackedTags> tags) {
        Map<Identifier, List<PackedRegistryEntry>> sentEntries = new HashMap<>();
        for (PackedRegistry registry : registries) {
            sentEntries
                    .computeIfAbsent(registry.registry(), identifier -> new ArrayList<>())
                    .addAll(registry.entries());
        }
        Map<Identifier, Map<Identifier, List<Integer>>> sentTags = new HashMap<>();
        for (PackedTags registry : tags) {
            sentTags.put(registry.registry(), registry.tags());
        }
        Map<RegistryKey<?>, Registry<?>> after = new HashMap<>(before);
        for (RegistryEntries<?> registry : typed.values()) {
            Registry<?> made = sent(
                    registry,
                    shipped.get(registry.key()),
                    before.get(registry.key()),
                    sentEntries.get(registry.key().identifier()),
                    sentTags.get(registry.key().identifier()));
            if (made != null) {
                after.put(registry.key(), made);
            }
        }
        return Map.copyOf(after);
    }

    private <E extends RegistryEntry> @Nullable Registry<E> sent(
            RegistryEntries<E> known,
            @Nullable Registry<?> shippedRegistry,
            @Nullable Registry<?> before,
            @Nullable List<PackedRegistryEntry> entries,
            @Nullable Map<Identifier, List<Integer>> tags) {
        if (entries != null && shippedRegistry != null) {
            @SuppressWarnings("unchecked")
            Registry<E> shippedEntries = (Registry<E>) shippedRegistry;
            return new SyncedRegistry<>(
                    known,
                    entries,
                    new SyncedTags<>(tags == null ? Map.of() : tags),
                    shippedEntries,
                    readers.forRegistry(known.key(), entries.size()));
        }
        if (tags == null || before == null) {
            return null;
        }
        @SuppressWarnings("unchecked")
        Registry<E> stored = (Registry<E>) before;
        return new RegistryWithSyncedTags<>(stored, new SyncedTags<>(tags));
    }
}
