/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.nbt.tag.TagType;

public final class CustomDataCodec implements Codec<Tag> {

    private final Codec<Tag> tag;

    public CustomDataCodec(Codec<Tag> tag) {
        this.tag = tag;
    }

    // CustomData.CODEC reads a compound, or a string it parses into one
    @Override
    public int skip(Buffer buffer, int index, int end) {
        if (index >= end) {
            return -1;
        }
        int type = buffer.byteAt(index);
        return type == TagType.COMPOUND.id() || type == TagType.STRING.id() ? tag.skip(buffer, index, end) : -1;
    }

    @Override
    public Tag decode(Buffer buffer, int index) {
        return tag.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, Tag value) {
        return tag.encode(buffer, index, value);
    }
}
