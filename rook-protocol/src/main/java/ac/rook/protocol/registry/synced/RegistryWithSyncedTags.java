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
import ac.rook.protocol.registry.tag.TagKey;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

final class RegistryWithSyncedTags<E extends RegistryEntry> implements Registry<E> {
    private final Registry<E> entries;
    private final SyncedTags<E> tags;

    RegistryWithSyncedTags(Registry<E> entries, SyncedTags<E> tags) {
        this.entries = entries;
        this.tags = tags;
    }

    @Override
    public @Nullable E byId(int id) {
        return entries.byId(id);
    }

    @Override
    public int idOf(E entry) {
        return entries.idOf(entry);
    }

    @Override
    public boolean contains(E entry) {
        return entries.contains(entry);
    }

    @Override
    public int size() {
        return entries.size();
    }

    @Override
    public List<E> entries() {
        return entries.entries();
    }

    @Override
    public @Nullable Tag data(E entry) {
        return entries.data(entry);
    }

    @Override
    public <D> @Nullable D definition(E entry, DefinitionKey<E, D> key) {
        return entries.definition(entry, key);
    }

    @Override
    public Set<E> tag(TagKey<E> tag) {
        return tags.tag(tag, entries);
    }
}
