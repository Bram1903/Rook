/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec;

import ac.rook.protocol.codec.sent.NumberedCodec;
import org.jspecify.annotations.Nullable;

public interface Codec<T> {
    int NO_FIXED_SIZE = -1;

    int skip(Buffer buffer, int index, int end);

    T decode(Buffer buffer, int index);

    int encode(Buffer buffer, int index, T value);

    // only for a codec whose skip fails on nothing but a cut, as the fields after it are read without that skip
    default int fixedSize() {
        return NO_FIXED_SIZE;
    }

    default @Nullable NumberedCodec<T> numbered() {
        return null;
    }
}
