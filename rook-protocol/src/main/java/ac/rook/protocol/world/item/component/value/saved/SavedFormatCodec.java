/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.saved;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.nbt.TagCodec;
import ac.rook.protocol.nbt.tag.Tag;

public final class SavedFormatCodec<T> implements Codec<T> {
    private final TagCodec<Tag> tag;
    private final SavedFormat<T> format;

    public SavedFormatCodec(TagCodec<Tag> tag, SavedFormat<T> format) {
        this.tag = tag;
        this.format = format;
    }

    // vanilla sends a component with no codec of its own as its saved tag, and fails on one it cannot read
    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = tag.skip(buffer, index, end);
        return next < 0 || format.read(tag.decode(buffer, index)) == null ? -1 : next;
    }

    @Override
    public T decode(Buffer buffer, int index) {
        T value = format.read(tag.decode(buffer, index));
        if (value == null) {
            throw new IllegalStateException("Cannot read a saved component before it is checked");
        }
        return value;
    }

    @Override
    public int encode(Buffer buffer, int index, T value) {
        return tag.encode(buffer, index, format.write(value));
    }
}
