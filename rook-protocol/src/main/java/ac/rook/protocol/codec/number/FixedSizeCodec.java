/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number;

import ac.rook.protocol.codec.Buffer;

public abstract class FixedSizeCodec implements NumberCodec {

    private final int size;
    private final NumberKind kind;

    protected FixedSizeCodec(int size, NumberKind kind) {
        this.size = size;
        this.kind = kind;
    }

    protected abstract void put(Buffer buffer, int index, long value);

    @Override
    public final int fixedSize() {
        return size;
    }

    @Override
    public final NumberKind kind() {
        return kind;
    }

    @Override
    public final int skip(Buffer buffer, int index, int end) {
        return end - index >= size ? index + size : -1;
    }

    @Override
    public final int encode(Buffer buffer, int index, long value) {
        put(buffer, index, value);
        return index + size;
    }
}
