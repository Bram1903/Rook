/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.constant;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.util.Map;

public final class SparseConstantCodec<T> implements Codec<T> {
    private final NumberCodec id;
    private final Map<Integer, T> byId;
    private final T unknown;

    public SparseConstantCodec(NumberCodec id, Map<Integer, T> byId, T unknown) {
        this.id = id;
        this.byId = Map.copyOf(byId);
        this.unknown = unknown;
    }

    public SparseConstantCodec(Map<Integer, T> byId, T unknown) {
        this(new VarIntCodec(), byId, unknown);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return id.skip(buffer, index, end);
    }

    @Override
    public T decode(Buffer buffer, int index) {
        return byId.getOrDefault((int) id.decode(buffer, index), unknown);
    }

    @Override
    public int encode(Buffer buffer, int index, T value) {
        for (Map.Entry<Integer, T> entry : byId.entrySet()) {
            if (entry.getValue().equals(value)) {
                return id.encode(buffer, index, entry.getKey());
            }
        }
        throw new IllegalArgumentException("No id for " + value + " in this release");
    }
}
