/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.registry.holder;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.Presence;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

public final class EitherHolderCodec<T> implements Codec<T> {
    private static final Presence HAS_HOLDER = new Presence();

    private final Codec<T> holder;
    private final Codec<Identifier> identifier;
    private final Function<Identifier, T> byKey;
    private final Function<T, @Nullable Identifier> keyOf;

    public EitherHolderCodec(
            Codec<T> holder,
            Codec<Identifier> identifier,
            Function<Identifier, T> byKey,
            Function<T, @Nullable Identifier> keyOf) {
        this.holder = holder;
        this.identifier = identifier;
        this.byKey = byKey;
        this.keyOf = keyOf;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        if (end - index < Byte.BYTES) {
            return -1;
        }
        int next = index + Byte.BYTES;
        return HAS_HOLDER.present(buffer, index) ? holder.skip(buffer, next, end) : identifier.skip(buffer, next, end);
    }

    @Override
    public T decode(Buffer buffer, int index) {
        int next = index + Byte.BYTES;
        return HAS_HOLDER.present(buffer, index)
                ? holder.decode(buffer, next)
                : byKey.apply(identifier.decode(buffer, next));
    }

    // vanilla's own items name an entry by its identifier, so an entry is written that way
    @Override
    public int encode(Buffer buffer, int index, T value) {
        Identifier key = keyOf.apply(value);
        if (key == null) {
            return holder.encode(buffer, HAS_HOLDER.encode(buffer, index, true), value);
        }
        return identifier.encode(buffer, HAS_HOLDER.encode(buffer, index, false), key);
    }
}
