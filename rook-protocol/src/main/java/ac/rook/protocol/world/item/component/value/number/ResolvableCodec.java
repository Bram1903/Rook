/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.number;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

public final class ResolvableCodec<N, T> implements Codec<T> {
    private static final NumberCodec GIVEN = new BooleanCodec();

    private final Codec<N> value;
    private final Codec<Identifier> key;
    private final Function<N, T> ofValue;
    private final Function<Identifier, T> ofKey;
    private final Function<T, @Nullable N> valueOf;
    private final Function<T, @Nullable Identifier> keyOf;

    public ResolvableCodec(
            Codec<N> value,
            Codec<Identifier> key,
            Function<N, T> ofValue,
            Function<Identifier, T> ofKey,
            Function<T, @Nullable N> valueOf,
            Function<T, @Nullable Identifier> keyOf) {
        this.value = value;
        this.key = key;
        this.ofValue = ofValue;
        this.ofKey = ofKey;
        this.valueOf = valueOf;
        this.keyOf = keyOf;
    }

    // a flag says whether the number itself follows or the key of its provider
    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = GIVEN.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        return hasValue(buffer, index) ? value.skip(buffer, at, end) : key.skip(buffer, at, end);
    }

    @Override
    public T decode(Buffer buffer, int index) {
        int at = index + Byte.BYTES;
        return hasValue(buffer, index) ? ofValue.apply(value.decode(buffer, at)) : ofKey.apply(key.decode(buffer, at));
    }

    @Override
    public int encode(Buffer buffer, int index, T resolvable) {
        N given = valueOf.apply(resolvable);
        if (given != null) {
            return value.encode(buffer, GIVEN.encode(buffer, index, 1), given);
        }
        Identifier provider = keyOf.apply(resolvable);
        if (provider == null) {
            throw new IllegalArgumentException("No value or key in " + resolvable);
        }
        return key.encode(buffer, GIVEN.encode(buffer, index, 0), provider);
    }

    private static boolean hasValue(Buffer buffer, int index) {
        return GIVEN.decode(buffer, index) != 0;
    }
}
