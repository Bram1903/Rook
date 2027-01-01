/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.nbt;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.nbt.tag.TagType;

import java.util.Objects;

// vanilla fails on a tag of the type end where it reads a value
public final class RequiredTagCodec<T extends Tag> implements Codec<T> {
    private final TagCodec<T> codec;

    public RequiredTagCodec(TagCodec<T> codec) {
        this.codec = codec;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return index < end && buffer.byteAt(index) != TagType.END.id() ? codec.skip(buffer, index, end) : -1;
    }

    @Override
    public T decode(Buffer buffer, int index) {
        return Objects.requireNonNull(codec.decode(buffer, index), "Cannot read a tag before it is checked");
    }

    @Override
    public int encode(Buffer buffer, int index, T value) {
        return codec.encode(buffer, index, Objects.requireNonNull(value));
    }
}
