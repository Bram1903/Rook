/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.value;

import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.RequiredCodec;
import org.jspecify.annotations.Nullable;

public record ValueCodec<T extends @Nullable Object>(
        Class<?> type, NullableCodec<T> codec, @Nullable NumberCodec number) {

    // a plain number is read without boxing it: a float from its bits and a boolean as not zero
    static <T extends @Nullable Object> ValueCodec<T> of(Class<?> type, NullableCodec<T> codec) {
        NumberCodec number = codec instanceof RequiredCodec<T>(BoxedCodec<T> boxed) ? boxed.numberCodec() : null;
        return new ValueCodec<>(type, codec, number);
    }
}
