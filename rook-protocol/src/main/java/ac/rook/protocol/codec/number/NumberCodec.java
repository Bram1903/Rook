/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import org.jspecify.annotations.Nullable;

public interface NumberCodec {

    int skip(Buffer buffer, int index, int end);

    long decode(Buffer buffer, int index);

    int encode(Buffer buffer, int index, long value);

    default int fixedSize() {
        return Codec.NO_FIXED_SIZE;
    }

    default @Nullable NumberKind kind() {
        return null;
    }
}
