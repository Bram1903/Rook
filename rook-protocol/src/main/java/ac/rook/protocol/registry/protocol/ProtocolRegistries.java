/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.protocol;

import ac.rook.protocol.data.ProtocolTable;
import ac.rook.protocol.data.ProtocolTables;
import ac.rook.protocol.log.LimitedLogger;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.RegistryKey;
import ac.rook.protocol.registry.definition.DefinitionContext;
import ac.rook.protocol.registry.definition.read.DefinitionReaders;
import ac.rook.protocol.registry.entry.RegistryEntries;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedTags;
import ac.rook.protocol.registry.synced.SyncedRegistryLoader;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ProtocolRegistries {
    private static final String REGISTRY_PREFIX = "registry/";
    private static final String TAG_PREFIX = "tag/";
    private static final String OLD_NAME_PREFIX = "old_name/";
    private static final int[] NO_IDS = new int[0];

    private final ProtocolTables tables;
    private final Map<RegistryKey<?>, OldNames<?>> oldNamesByKey;
    private final DefinitionReaders readers;
    private final Map<RegistryKey<?>, Registry<?>> byKey;
    private final SyncedRegistryLoader sent;

    public ProtocolRegistries(List<RegistryEntries<?>> entries, ProtocolTables tables, LimitedLogger unreadable) {
        this.tables = tables;
        this.oldNamesByKey = oldNamesByKey(entries, tables);
        this.readers = new DefinitionReaders(new DefinitionContext(tables.protocol(), oldNamesByKey), unreadable);
        this.byKey = registriesByKey(entries, tables, readers);
        this.sent = new SyncedRegistryLoader(entries, byKey, readers);
    }

    private ProtocolRegistries(
            ProtocolTables tables,
            Map<RegistryKey<?>, OldNames<?>> oldNamesByKey,
            DefinitionReaders readers,
            Map<RegistryKey<?>, Registry<?>> byKey,
            SyncedRegistryLoader sent) {
        this.tables = tables;
        this.oldNamesByKey = oldNamesByKey;
        this.readers = readers;
        this.byKey = byKey;
        this.sent = sent;
    }

    public ProtocolRegistries with(List<PackedRegistry> registries, List<PackedTags> tags) {
        return new ProtocolRegistries(tables, oldNamesByKey, readers, sent.apply(byKey, registries, tags), sent);
    }

    // the registries of the release itself, without what a server sent
    public ProtocolRegistries shipped() {
        Map<RegistryKey<?>, Registry<?>> shipped = sent.shipped();
        return byKey == shipped ? this : new ProtocolRegistries(tables, oldNamesByKey, readers, shipped, sent);
    }

    public <E extends RegistryEntry> Registry<E> registry(RegistryKey<E> key) {
        Registry<?> registry = byKey.get(key);
        if (registry == null) {
            throw new IllegalArgumentException("No typed registry " + key.identifier());
        }
        @SuppressWarnings("unchecked")
        Registry<E> typed = (Registry<E>) registry;
        return typed;
    }

    // whether an id means the same entry in both
    public boolean sameIds(ProtocolRegistries other) {
        if (byKey == other.byKey) {
            return true;
        }
        for (Map.Entry<RegistryKey<?>, Registry<?>> registry : byKey.entrySet()) {
            Registry<?> entries = registry.getValue();
            Registry<?> others = other.byKey.get(registry.getKey());
            if (entries != others && (others == null || !entries.entries().equals(others.entries()))) {
                return false;
            }
        }
        return true;
    }

    public <E extends RegistryEntry> OldNames<E> oldNames() {
        OldNames<?> oldNames = oldNamesByKey.get(Registries.BLOCK);
        if (oldNames == null) {
            throw new IllegalArgumentException("No typed registry " + Registries.BLOCK.identifier());
        }
        @SuppressWarnings("unchecked")
        OldNames<E> typed = (OldNames<E>) oldNames;
        return typed;
    }

    private static Map<RegistryKey<?>, OldNames<?>> oldNamesByKey(
            List<RegistryEntries<?>> entries, ProtocolTables tables) {
        Map<RegistryKey<?>, OldNames<?>> oldNames = HashMap.newHashMap(entries.size());
        for (RegistryEntries<?> registryEntries : entries) {
            String oldName = OLD_NAME_PREFIX + pathOf(registryEntries);
            oldNames.put(
                    registryEntries.key(),
                    new OldNames<>(
                            tableOf(registryEntries, tables),
                            tables.hasTable(oldName) ? tables.table(oldName) : null,
                            registryEntries));
        }
        return Map.copyOf(oldNames);
    }

    private static Map<RegistryKey<?>, Registry<?>> registriesByKey(
            List<RegistryEntries<?>> entries, ProtocolTables tables, DefinitionReaders readers) {
        Map<RegistryKey<?>, Registry<?>> registries = HashMap.newHashMap(entries.size());
        for (RegistryEntries<?> registryEntries : entries) {
            ProtocolTable table = tableOf(registryEntries, tables);
            registries.put(
                    registryEntries.key(),
                    new ProtocolRegistry<>(
                            table,
                            registryEntries,
                            tables.tags(TAG_PREFIX + pathOf(registryEntries)),
                            tables.definitions(),
                            readers.forRegistry(registryEntries.key(), table.size())));
        }
        return Map.copyOf(registries);
    }

    private static ProtocolTable tableOf(RegistryEntries<?> entries, ProtocolTables tables) {
        String name = entries.table().name();
        return tables.hasTable(name) ? tables.table(name) : new ProtocolTable(entries.table(), NO_IDS, NO_IDS);
    }

    private static String pathOf(RegistryEntries<?> entries) {
        return entries.table().name().substring(REGISTRY_PREFIX.length());
    }
}
