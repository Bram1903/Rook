/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.composite;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.util.List;

public final class DispatchCodec<T> implements Codec<T> {
    private static final NumberCodec TYPE = new VarIntCodec();

    private final List<Kind<T, ? extends T>> kinds;

    public DispatchCodec(List<Kind<T, ? extends T>> kinds) {
        this.kinds = List.copyOf(kinds);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = TYPE.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long id = TYPE.decode(buffer, index);
        return id < 0 || id >= kinds.size() ? -1 : kinds.get((int) id).codec().skip(buffer, at, end);
    }

    @Override
    public T decode(Buffer buffer, int index) {
        Kind<T, ? extends T> kind = kinds.get((int) TYPE.decode(buffer, index));
        return kind.codec().decode(buffer, TYPE.skip(buffer, index, buffer.length()));
    }

    @Override
    public int encode(Buffer buffer, int index, T value) {
        for (int id = 0; id < kinds.size(); id++) {
            Kind<T, ? extends T> kind = kinds.get(id);
            if (kind.type().isInstance(value)) {
                return kind.encode(buffer, TYPE.encode(buffer, index, id), value);
            }
        }
        throw new IllegalArgumentException("Unknown kind of " + value + " in this release");
    }

    public record Kind<T, K extends T>(Class<K> type, Codec<K> codec) {

        int encode(Buffer buffer, int index, T value) {
            return codec.encode(buffer, index, type.cast(value));
        }
    }
}
