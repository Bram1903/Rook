/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.tag;

import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.entry.RegistryEntries;
import org.jspecify.annotations.Nullable;

import java.util.AbstractSet;
import java.util.Iterator;
import java.util.NoSuchElementException;

public final class TagSet<E extends RegistryEntry> extends AbstractSet<E> {
    private final Tag tag;
    private final RegistryEntries<E> entries;

    private TagSet(Tag tag, RegistryEntries<E> entries) {
        this.tag = tag;
        this.entries = entries;
    }

    public static <E extends RegistryEntry> @Nullable TagSet<E> of(
            RegistryTags tags, String name, RegistryEntries<E> entries) {
        Tag tag = tags.tag(name);
        return tag == null ? null : new TagSet<>(tag, entries);
    }

    @Override
    public boolean contains(@Nullable Object object) {
        return object instanceof RegistryEntry entry && tag.contains(entries.numberOf(entry));
    }

    @Override
    public int size() {
        return tag.size();
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private int index;

            @Override
            public boolean hasNext() {
                return index < tag.size();
            }

            @Override
            public E next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }
                return entries.entry(tag.member(index++));
            }
        };
    }
}
