/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.synced;

import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.definition.DefinitionKey;
import ac.rook.protocol.registry.definition.read.ReadDefinitions;
import ac.rook.protocol.registry.entry.RegistryEntries;
import ac.rook.protocol.registry.packed.PackedRegistryEntry;
import ac.rook.protocol.registry.tag.TagKey;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class SyncedRegistry<E extends RegistryEntry> implements Registry<E> {
    private final @Nullable RegistryEntry[] byId;
    private final List<E> entries;
    private final Map<E, Integer> ids;
    private final @Nullable Tag[] data;
    private final SyncedTags<E> tags;
    private final Registry<E> shipped;
    private final ReadDefinitions read;

    // vanilla's client fails on a registry that names an entry twice
    SyncedRegistry(
            RegistryEntries<E> known,
            List<PackedRegistryEntry> sent,
            SyncedTags<E> tags,
            Registry<E> shipped,
            ReadDefinitions read) {
        @Nullable RegistryEntry[] byId = new RegistryEntry[sent.size()];
        @Nullable Tag[] data = new Tag[sent.size()];
        List<E> entries = new ArrayList<>(sent.size());
        Map<E, Integer> ids = HashMap.newHashMap(sent.size());
        for (int id = 0; id < sent.size(); id++) {
            PackedRegistryEntry packed = sent.get(id);
            E entry = known.entryOf(packed.identifier());
            if (ids.putIfAbsent(entry, id) != null) {
                throw new IllegalArgumentException(
                        "Duplicate entry " + packed.identifier() + " in registry " + known.key());
            }
            entries.add(entry);
            byId[id] = entry;
            data[id] = packed.data();
        }

        this.byId = byId;
        this.entries = List.copyOf(entries);
        this.ids = Map.copyOf(ids);
        this.data = data;
        this.tags = tags;
        this.shipped = shipped;
        this.read = read;
    }

    @Override
    @SuppressWarnings("unchecked")
    public @Nullable E byId(int id) {
        return id >= 0 && id < byId.length ? (E) byId[id] : null;
    }

    @Override
    public int idOf(E entry) {
        Integer id = ids.get(entry);
        return id == null ? -1 : id;
    }

    @Override
    public boolean contains(E entry) {
        return ids.containsKey(entry);
    }

    @Override
    public int size() {
        return entries.size();
    }

    @Override
    public List<E> entries() {
        return entries;
    }

    // a server leaves out the data both sides have, and the client reads its own
    @Override
    public @Nullable Tag data(E entry) {
        int id = idOf(entry);
        if (id < 0) {
            return null;
        }
        Tag sent = data[id];
        return sent != null ? sent : shipped.data(entry);
    }

    @Override
    public <D> @Nullable D definition(E entry, DefinitionKey<E, D> key) {
        return read.definition(idOf(entry), entry, key, this);
    }

    @Override
    public Set<E> tag(TagKey<E> tag) {
        return tags.tag(tag, this);
    }
}
