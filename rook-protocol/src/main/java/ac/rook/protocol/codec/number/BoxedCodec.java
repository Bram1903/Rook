/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;

import java.util.function.LongFunction;
import java.util.function.ToLongFunction;

public final class BoxedCodec<T> implements Codec<T> {
    private final NumberCodec codec;
    private final LongFunction<T> box;
    private final ToLongFunction<T> unbox;

    private BoxedCodec(NumberCodec codec, LongFunction<T> box, ToLongFunction<T> unbox) {
        this.codec = codec;
        this.box = box;
        this.unbox = unbox;
    }

    public static BoxedCodec<Byte> ofByte(NumberCodec codec) {
        return new BoxedCodec<>(codec, value -> (byte) value, Byte::longValue);
    }

    public static BoxedCodec<Integer> ofInt(NumberCodec codec) {
        return new BoxedCodec<>(codec, value -> (int) value, Integer::longValue);
    }

    public static BoxedCodec<Boolean> ofBoolean(NumberCodec codec) {
        return new BoxedCodec<>(codec, value -> value != 0, flag -> flag ? 1 : 0);
    }

    public static BoxedCodec<Long> ofLong(NumberCodec codec) {
        return new BoxedCodec<>(codec, value -> value, Long::longValue);
    }

    public static BoxedCodec<Float> ofFloat(NumberCodec codec) {
        return new BoxedCodec<>(codec, value -> Float.intBitsToFloat((int) value), Float::floatToRawIntBits);
    }

    public NumberCodec numberCodec() {
        return codec;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return codec.skip(buffer, index, end);
    }

    @Override
    public T decode(Buffer buffer, int index) {
        return box.apply(codec.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, T value) {
        return codec.encode(buffer, index, unbox.applyAsLong(value));
    }
}
