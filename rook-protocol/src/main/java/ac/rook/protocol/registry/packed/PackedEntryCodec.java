/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.packed;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.Presence;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.nbt.tag.TagType;
import ac.rook.protocol.registry.Identifier;

public final class PackedEntryCodec implements Codec<PackedRegistryEntry> {
    private static final Presence PRESENCE = new Presence();

    private final Codec<Identifier> identifier;
    private final TagCodec<Tag> data;

    public PackedEntryCodec(Codec<Identifier> identifier, TagCodec<Tag> data) {
        this.identifier = identifier;
        this.data = data;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = identifier.skip(buffer, index, end);
        return next < 0 ? -1 : PRESENCE.skip(buffer, next, end, this::skipData);
    }

    private int skipData(Buffer buffer, int index, int end) {
        return index < end && buffer.byteAt(index) == TagType.END.id() ? -1 : data.skip(buffer, index, end);
    }

    @Override
    public PackedRegistryEntry decode(Buffer buffer, int index) {
        Identifier name = identifier.decode(buffer, index);
        int presence = identifier.skip(buffer, index, buffer.length());
        Tag tag = PRESENCE.present(buffer, presence) ? data.decode(buffer, presence + Byte.BYTES) : null;
        return new PackedRegistryEntry(name, tag);
    }

    @Override
    public int encode(Buffer buffer, int index, PackedRegistryEntry value) {
        int next = identifier.encode(buffer, index, value.identifier());
        Tag tag = value.data();
        next = PRESENCE.encode(buffer, next, tag != null);
        return tag == null ? next : data.encode(buffer, next, tag);
    }
}
