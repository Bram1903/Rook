/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.player.list;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.optional.NullableCodec;
import org.jspecify.annotations.Nullable;

import java.util.function.BiFunction;
import java.util.function.Function;

public record EntryPart<E, T>(
        NullableCodec<T> codec, Function<E, @Nullable T> value, BiFunction<E, @Nullable T, E> with) {

    int skip(Buffer buffer, int index, int end) {
        return codec.skip(buffer, index, end);
    }

    E read(E entry, Buffer buffer, int index) {
        return with.apply(entry, codec.decode(buffer, index));
    }

    int write(Buffer buffer, int index, E entry) {
        return codec.encode(buffer, index, value.apply(entry));
    }
}
