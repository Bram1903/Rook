/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteOrder;

// two polynomials over the prime 2^61 - 1, each at its own key, over every other seven bytes: without the keys nobody
// makes two byte strings that hash alike
final class KeyedHash {
    private static final VarHandle LONG = MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.BIG_ENDIAN);
    private static final long PRIME = (1L << 61) - 1;
    private static final int BYTES_AT_ONCE = Long.BYTES - 1;

    private KeyedHash() {}

    static long of(byte[] bytes, int index, int length, long key, long otherKey) {
        int at = index;
        int end = index + length;
        long hash = length;
        long other = 0;
        for (; end - at > 2 * BYTES_AT_ONCE; at += 2 * BYTES_AT_ONCE) {
            hash = plus(times(hash, key), (long) LONG.get(bytes, at) >>> Byte.SIZE);
            other = plus(times(other, otherKey), (long) LONG.get(bytes, at + BYTES_AT_ONCE) >>> Byte.SIZE);
        }
        for (; at < end; at++) {
            hash = plus(times(hash, key), bytes[at] & 0xFF);
        }
        return plus(hash, other);
    }

    private static long times(long hash, long key) {
        long low = hash * key;
        return plus(Math.multiplyHigh(hash, key) << 3 | low >>> 61, low & PRIME);
    }

    private static long plus(long hash, long added) {
        long sum = hash + added;
        return sum >= PRIME ? sum - PRIME : sum;
    }
}
