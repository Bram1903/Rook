/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.optional;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.sent.NumberedCodec;
import org.jspecify.annotations.Nullable;

public interface NullableCodec<T> {

    int skip(Buffer buffer, int index, int end);

    @Nullable
    T decode(Buffer buffer, int index);

    int encode(Buffer buffer, int index, @Nullable T value);

    default @Nullable NumberedCodec<T> numbered() {
        return null;
    }
}
