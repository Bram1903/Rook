/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.book;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;

public final class FilterableCodec<T> implements Codec<Filterable<T>> {
    private final Codec<T> raw;
    private final NullableCodec<T> filtered;

    public FilterableCodec(Codec<T> text) {
        this.raw = text;
        this.filtered = new OptionalValueCodec<>(text);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = raw.skip(buffer, index, end);
        return at < 0 ? -1 : filtered.skip(buffer, at, end);
    }

    @Override
    public Filterable<T> decode(Buffer buffer, int index) {
        return new Filterable<>(
                raw.decode(buffer, index), filtered.decode(buffer, raw.skip(buffer, index, buffer.length())));
    }

    @Override
    public int encode(Buffer buffer, int index, Filterable<T> value) {
        return filtered.encode(buffer, raw.encode(buffer, index, value.raw()), value.filtered());
    }
}
