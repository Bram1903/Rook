/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.collection;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;

public final class Presence {
    private static final NumberCodec FLAG = new BooleanCodec();

    public int skip(Buffer buffer, int index, int end, Value value) {
        int next = FLAG.skip(buffer, index, end);
        if (next < 0 || !present(buffer, index)) {
            return next;
        }
        return value.skip(buffer, next, end);
    }

    public boolean present(Buffer buffer, int index) {
        return FLAG.decode(buffer, index) != 0;
    }

    public int encode(Buffer buffer, int index, boolean present) {
        return FLAG.encode(buffer, index, present ? 1 : 0);
    }

    public interface Value {

        int skip(Buffer buffer, int index, int end);
    }
}
