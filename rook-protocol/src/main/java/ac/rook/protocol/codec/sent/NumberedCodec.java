/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.sent;

import ac.rook.protocol.codec.Buffer;
import org.jspecify.annotations.Nullable;

public interface NumberedCodec<T> {
    long NO_NUMBER = Long.MIN_VALUE;

    long number(Buffer buffer, int index);

    int encodeNumber(Buffer buffer, int index, long number);

    long numberOf(@Nullable T value);

    @Nullable
    T valueOf(long number);
}
