/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.protocol;

import ac.rook.protocol.data.ProtocolTable;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.definition.DefinitionKey;
import ac.rook.protocol.registry.definition.data.ProtocolDefinitions;
import ac.rook.protocol.registry.definition.read.ReadDefinitions;
import ac.rook.protocol.registry.entry.RegistryEntries;
import ac.rook.protocol.registry.tag.RegistryTags;
import ac.rook.protocol.registry.tag.TagKey;
import ac.rook.protocol.registry.tag.TagSet;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class ProtocolRegistry<E extends RegistryEntry> implements Registry<E> {
    private final ProtocolTable table;
    private final RegistryEntries<E> entries;
    private final @Nullable RegistryTags tags;
    private final ProtocolDefinitions definitions;
    private final ReadDefinitions read;
    private final int size;
    private final Map<TagKey<E>, Set<E>> tagSets = new ConcurrentHashMap<>();
    private volatile @Nullable List<E> inOrder;

    ProtocolRegistry(
            ProtocolTable table,
            RegistryEntries<E> entries,
            @Nullable RegistryTags tags,
            ProtocolDefinitions definitions,
            ReadDefinitions read) {
        this.table = table;
        this.entries = entries;
        this.tags = tags;
        this.definitions = definitions;
        this.read = read;
        this.size = countEntries(table);
    }

    private static int countEntries(ProtocolTable table) {
        int count = 0;
        for (int id = 0; id < table.size(); id++) {
            if (table.entry(id) >= 0) {
                count++;
            }
        }
        return count;
    }

    @Override
    public @Nullable E byId(int id) {
        int number = table.entry(id);
        return number < 0 ? null : entries.entry(number);
    }

    @Override
    public int idOf(E entry) {
        return table.id(entries.numberOf(entry));
    }

    @Override
    public boolean contains(E entry) {
        return idOf(entry) >= 0;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public List<E> entries() {
        List<E> built = inOrder;
        if (built == null) {
            built = buildEntries();
            inOrder = built;
        }
        return built;
    }

    private List<E> buildEntries() {
        List<E> built = new ArrayList<>(size);
        for (int id = 0; id < table.size(); id++) {
            E entry = byId(id);
            if (entry != null) {
                built.add(entry);
            }
        }
        return List.copyOf(built);
    }

    @Override
    public @Nullable Tag data(E entry) {
        return definitions.tag(table.table().name(), idOf(entry));
    }

    @Override
    public <D> @Nullable D definition(E entry, DefinitionKey<E, D> key) {
        return read.definition(idOf(entry), entry, key, this);
    }

    @Override
    public Set<E> tag(TagKey<E> tag) {
        Set<E> known = tagSets.get(tag);
        if (known != null) {
            return known;
        }
        TagSet<E> made = tags == null ? null : TagSet.of(tags, storedName(tag.identifier()), entries);
        if (made == null) {
            return Set.of();
        }
        Set<E> earlier = tagSets.putIfAbsent(tag, made);
        return earlier != null ? earlier : made;
    }

    private static String storedName(Identifier identifier) {
        return identifier.namespace().equals(Identifier.DEFAULT_NAMESPACE) ? identifier.path() : identifier.toString();
    }
}
