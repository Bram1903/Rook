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
import ac.rook.protocol.registry.tag.TagKey;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class SyncedTags<E extends RegistryEntry> {
    private final Map<Identifier, List<Integer>> ids;
    private final Map<TagKey<E>, Set<E>> sets = new ConcurrentHashMap<>();

    SyncedTags(Map<Identifier, List<Integer>> ids) {
        this.ids = ids;
    }

    Set<E> tag(TagKey<E> tag, Registry<E> registry) {
        Set<E> known = sets.get(tag);
        if (known != null) {
            return known;
        }
        List<Integer> members = ids.get(tag.identifier());
        if (members == null) {
            return Set.of();
        }
        Set<E> made = new SyncedTagSet<>(members, registry);
        Set<E> earlier = sets.putIfAbsent(tag, made);
        return earlier != null ? earlier : made;
    }
}
