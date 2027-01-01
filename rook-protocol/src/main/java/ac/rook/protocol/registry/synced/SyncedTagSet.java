/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.synced;

import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.RegistryEntry;
import org.jspecify.annotations.Nullable;

import java.util.AbstractSet;
import java.util.BitSet;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

final class SyncedTagSet<E extends RegistryEntry> extends AbstractSet<E> {
    private final BitSet ids = new BitSet();
    private final Registry<E> registry;

    // vanilla's client passes over an id its registry lacks
    SyncedTagSet(List<Integer> members, Registry<E> registry) {
        this.registry = registry;

        for (int id : members) {
            if (registry.byId(id) != null) {
                ids.set(id);
            }
        }
    }

    @Override
    public boolean contains(@Nullable Object object) {
        if (!(object instanceof RegistryEntry entry)) {
            return false;
        }
        @SuppressWarnings("unchecked")
        int id = registry.idOf((E) entry);
        return id >= 0 && ids.get(id);
    }

    @Override
    public int size() {
        return ids.cardinality();
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private int next = ids.nextSetBit(0);

            @Override
            public boolean hasNext() {
                return next >= 0;
            }

            @Override
            public E next() {
                if (next < 0) {
                    throw new NoSuchElementException();
                }
                E entry = Objects.requireNonNull(registry.byId(next));
                next = ids.nextSetBit(next + 1);
                return entry;
            }
        };
    }
}
