/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry;

import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.definition.DefinitionKey;
import ac.rook.protocol.registry.tag.TagKey;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

public interface Registry<E extends RegistryEntry> {

    @Nullable
    E byId(int id);

    int idOf(E entry);

    boolean contains(E entry);

    int size();

    List<E> entries();

    @Nullable
    Tag data(E entry);

    <D> @Nullable D definition(E entry, DefinitionKey<E, D> key);

    Set<E> tag(TagKey<E> tag);
}
