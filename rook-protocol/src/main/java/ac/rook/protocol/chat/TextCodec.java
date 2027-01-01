/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.nbt.tag.TagType;

import java.util.Objects;

public final class TextCodec implements Codec<Text> {

    private static final int LIST_COUNT = 2 * Byte.BYTES;

    private final TagCodec<Tag> tag;

    TextCodec(TagCodec<Tag> tag) {
        this.tag = tag;
    }

    // ComponentSerialization reads a string, a compound or a list that is not empty
    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = tag.skip(buffer, index, end);
        if (next < 0) {
            return -1;
        }
        int type = buffer.byteAt(index);
        boolean text = type == TagType.STRING.id()
                || type == TagType.COMPOUND.id()
                || (type == TagType.LIST.id() && buffer.intAt(index + LIST_COUNT) > 0);
        return text ? next : -1;
    }

    @Override
    public Text decode(Buffer buffer, int index) {
        return new Text(Objects.requireNonNull(tag.decode(buffer, index), "Cannot read a text before it is checked"));
    }

    @Override
    public int encode(Buffer buffer, int index, Text value) {
        return tag.encode(buffer, index, value.tag());
    }
}
