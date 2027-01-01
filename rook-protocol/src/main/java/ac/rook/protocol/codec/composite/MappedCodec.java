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

public final class MappedCodec<S, T> implements Codec<T> {
    private final Codec<S> sent;
    private final Function<S, T> read;
    private final Function<T, S> write;

    public MappedCodec(Codec<S> sent, Function<S, T> read, Function<T, S> write) {
        this.sent = sent;
        this.read = read;
        this.write = write;
    }

    @Override
    public int fixedSize() {
        return sent.fixedSize();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return sent.skip(buffer, index, end);
    }

    @Override
    public T decode(Buffer buffer, int index) {
        return read.apply(sent.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, T value) {
        return sent.encode(buffer, index, write.apply(value));
    }
}
