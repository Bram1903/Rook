/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;

public final class UnitCodec<T> implements Codec<T> {
    private final T value;

    public UnitCodec(T value) {
        this.value = value;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return index;
    }

    @Override
    public T decode(Buffer buffer, int index) {
        return value;
    }

    @Override
    public int encode(Buffer buffer, int index, T value) {
        return index;
    }
}
