/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.composite;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;

import java.util.function.BiFunction;
import java.util.function.Function;

public final class CompositeCodec<A, B, T> implements Codec<T> {
    private final Codec<A> first;
    private final Function<T, A> firstOf;
    private final Codec<B> second;
    private final Function<T, B> secondOf;
    private final BiFunction<A, B, T> make;

    public CompositeCodec(
            Codec<A> first,
            Function<T, A> firstOf,
            Codec<B> second,
            Function<T, B> secondOf,
            BiFunction<A, B, T> make) {
        this.first = first;
        this.firstOf = firstOf;
        this.second = second;
        this.secondOf = secondOf;
        this.make = make;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = first.skip(buffer, index, end);
        return next < 0 ? -1 : second.skip(buffer, next, end);
    }

    @Override
    public T decode(Buffer buffer, int index) {
        A read = first.decode(buffer, index);
        return make.apply(read, second.decode(buffer, first.skip(buffer, index, buffer.length())));
    }

    @Override
    public int encode(Buffer buffer, int index, T value) {
        int next = first.encode(buffer, index, firstOf.apply(value));
        return second.encode(buffer, next, secondOf.apply(value));
    }
}
