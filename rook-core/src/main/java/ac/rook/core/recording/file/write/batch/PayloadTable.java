/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file.write.batch;

import lombok.AccessLevel;
import lombok.Getter;

import java.security.DigestException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

// the large payloads a file has already, by 128 bits of their SHA-256, so nobody can send two that look like one. Open
// addressing over longs, as every recorded player has a table
final class PayloadTable {

    static final int NEW = -1;

    private static final int MAX_PAYLOADS = 1 << 16;
    private static final int INITIAL_SLOTS = 1 << 8;
    private static final int SLOT_LONGS = 2;
    private static final int DIGEST_BYTES = 32;

    private final MessageDigest digest;
    private final byte[] hash = new byte[DIGEST_BYTES];
    private long[] hashes = new long[INITIAL_SLOTS * SLOT_LONGS];
    private int[] numbers = new int[INITIAL_SLOTS]; // 0 for a free slot, else the number of the payload plus 1
    private int stored;

    @Getter(AccessLevel.PACKAGE)
    private int count;

    PayloadTable() {
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException missing) {
            throw new IllegalStateException(missing);
        }
    }

    int find(byte[] bytes, int from, int length) {
        long high = digest(bytes, from, length);
        long low = longAt(Long.BYTES);
        int slot = slot(high, low);
        if (numbers[slot] != 0) {
            return numbers[slot] - 1;
        }
        count++;
        if (stored < MAX_PAYLOADS) {
            put(slot, high, low, count);
            stored++;
            if (stored * 2 > numbers.length) {
                grow();
            }
        }
        return NEW;
    }

    private int slot(long high, long low) {
        int slot = (int) high & numbers.length - 1;
        while (numbers[slot] != 0 && (hashes[slot * SLOT_LONGS] != high || hashes[slot * SLOT_LONGS + 1] != low)) {
            slot = slot + 1 & numbers.length - 1;
        }
        return slot;
    }

    private void put(int slot, long high, long low, int number) {
        hashes[slot * SLOT_LONGS] = high;
        hashes[slot * SLOT_LONGS + 1] = low;
        numbers[slot] = number;
    }

    private void grow() {
        long[] oldHashes = hashes;
        int[] oldNumbers = numbers;
        hashes = new long[oldHashes.length * 2];
        numbers = new int[oldNumbers.length * 2];
        for (int index = 0; index < oldNumbers.length; index++) {
            if (oldNumbers[index] != 0) {
                long high = oldHashes[index * SLOT_LONGS];
                long low = oldHashes[index * SLOT_LONGS + 1];
                put(slot(high, low), high, low, oldNumbers[index]);
            }
        }
    }

    private long digest(byte[] bytes, int from, int length) {
        digest.update(bytes, from, length);
        try {
            digest.digest(hash, 0, DIGEST_BYTES);
        } catch (DigestException impossible) {
            throw new IllegalStateException(impossible);
        }
        return longAt(0);
    }

    private long longAt(int from) {
        long value = 0;
        for (int index = 0; index < Long.BYTES; index++) {
            value = value << Byte.SIZE | hash[from + index] & 0xFF;
        }
        return value;
    }
}
