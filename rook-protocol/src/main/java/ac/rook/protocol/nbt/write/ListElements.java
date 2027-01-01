/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt.write;

import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.nbt.tag.TagType;

import java.util.List;

final class ListElements {
    private static final String WRAPPER = "";

    private final boolean wraps;

    ListElements(boolean wraps) {
        this.wraps = wraps;
    }

    TagType type(List<Tag> tags) {
        if (tags.isEmpty()) {
            return TagType.END;
        }
        TagType first = TagType.of(tags.getFirst());
        for (Tag tag : tags) {
            if (TagType.of(tag) != first) {
                if (!wraps) {
                    throw new IllegalArgumentException("Expected tags of one type in a list of this release");
                }
                return TagType.COMPOUND;
            }
        }
        return first;
    }

    // vanilla puts an element of a mixed list, or a compound that looks like one, in a compound under ""
    Tag wrapped(TagType element, Tag tag) {
        if (!wraps || element != TagType.COMPOUND || (tag instanceof CompoundTag compound && !isWrapper(compound))) {
            return tag;
        }
        return CompoundTag.builder().put(WRAPPER, tag).build();
    }

    private static boolean isWrapper(CompoundTag compound) {
        return compound.size() == 1 && compound.contains(WRAPPER);
    }
}
