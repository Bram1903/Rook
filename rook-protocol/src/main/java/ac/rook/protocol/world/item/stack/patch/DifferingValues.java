/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.stack.patch;

import ac.rook.protocol.codec.Buffer;

import java.security.SecureRandom;
import java.util.concurrent.atomic.AtomicLongArray;

// the pairs of long values that were compared in full and differ, by a hash of their bytes under a key drawn at
// start, so that no value can be made to pass for another one
final class DifferingValues {
    private static final int PAIRS = 1 << 15;
    private static final int TRIES = 4;
    private static final int KEY_BITS = 60;

    private final AtomicLongArray pairs = new AtomicLongArray(PAIRS);
    private final long key;
    private final long otherKey;
    private final long lowFactor;
    private final long highFactor;

    DifferingValues() {
        SecureRandom random = new SecureRandom();
        this.key = (random.nextLong() >>> Long.SIZE - KEY_BITS) + 2;
        this.otherKey = (random.nextLong() >>> Long.SIZE - KEY_BITS) + 2;
        this.lowFactor = random.nextLong() | 1;
        this.highFactor = random.nextLong() | 1;
    }

    long hash(int component, Buffer bytes, int start, int length) {
        long hash = bytes.keyedHash(start, length, key, otherKey) * highFactor + component;
        return hash == 0 ? 1 : hash;
    }

    boolean holds(long hash, long other) {
        long pair = pair(hash, other);
        int first = first(pair);
        for (int tried = 0; tried < TRIES; tried++) {
            if (pairs.get(first + tried & PAIRS - 1) == pair) {
                return true;
            }
        }
        return false;
    }

    // a full row loses the pair that stands where this one hashes to
    void add(long hash, long other) {
        long pair = pair(hash, other);
        int first = first(pair);
        for (int tried = 0; tried < TRIES; tried++) {
            int index = first + tried & PAIRS - 1;
            long held = pairs.get(index);
            if (held == pair || held == 0 && pairs.compareAndSet(index, 0, pair)) {
                return;
            }
        }
        pairs.set(first, pair);
    }

    private long pair(long hash, long other) {
        long pair =
                Math.min(hash, other) * lowFactor + Long.rotateLeft(Math.max(hash, other), Integer.SIZE) * highFactor;
        return pair == 0 ? 1 : pair;
    }

    private int first(long pair) {
        return (int) (pair * lowFactor >>> Long.SIZE - Integer.numberOfTrailingZeros(PAIRS));
    }
}
