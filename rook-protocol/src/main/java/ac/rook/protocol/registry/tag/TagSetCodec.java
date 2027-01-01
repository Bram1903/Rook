/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.tag;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.registry.holder.HolderSet;

public final class TagSetCodec<E extends RegistryEntry> implements Codec<HolderSet<E>> {
    private final Codec<Identifier> identifier;

    public TagSetCodec(Codec<Identifier> identifier) {
        this.identifier = identifier;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return identifier.skip(buffer, index, end);
    }

    @Override
    public HolderSet<E> decode(Buffer buffer, int index) {
        return HolderSet.of(new TagKey<>(identifier.decode(buffer, index)));
    }

    @Override
    public int encode(Buffer buffer, int index, HolderSet<E> value) {
        TagKey<E> tag = value.tag();
        if (tag == null) {
            throw new IllegalArgumentException(
                    "Cannot send the entries " + value.entries() + " in place of a tag in this release");
        }
        return identifier.encode(buffer, index, tag.identifier());
    }
}
