/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.composite;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;

import java.util.function.Function;

public final class ThreePartCodec<A, B, C, T> implements Codec<T> {

    public interface Make<A, B, C, T> {

        T of(A first, B second, C third);
    }

    private final Codec<A> first;
    private final Function<T, A> firstOf;
    private final Codec<B> second;
    private final Function<T, B> secondOf;
    private final Codec<C> third;
    private final Function<T, C> thirdOf;
    private final Make<A, B, C, T> make;

    public ThreePartCodec(
            Codec<A> first,
            Function<T, A> firstOf,
            Codec<B> second,
            Function<T, B> secondOf,
            Codec<C> third,
            Function<T, C> thirdOf,
            Make<A, B, C, T> make) {
        this.first = first;
        this.firstOf = firstOf;
        this.second = second;
        this.secondOf = secondOf;
        this.third = third;
        this.thirdOf = thirdOf;
        this.make = make;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = first.skip(buffer, index, end);
        at = at < 0 ? -1 : second.skip(buffer, at, end);
        return at < 0 ? -1 : third.skip(buffer, at, end);
    }

    @Override
    public T decode(Buffer buffer, int index) {
        int secondAt = first.skip(buffer, index, buffer.length());
        int thirdAt = second.skip(buffer, secondAt, buffer.length());
        return make.of(first.decode(buffer, index), second.decode(buffer, secondAt), third.decode(buffer, thirdAt));
    }

    @Override
    public int encode(Buffer buffer, int index, T value) {
        int at = first.encode(buffer, index, firstOf.apply(value));
        at = second.encode(buffer, at, secondOf.apply(value));
        return third.encode(buffer, at, thirdOf.apply(value));
    }
}
