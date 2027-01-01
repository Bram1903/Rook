/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.storage;

// a long holds as many whole numbers as fit and the rest of it is left empty
public final class LongPacking {
    public int length(int entries, int bits) {
        int perLong = Long.SIZE / bits;
        return (entries + perLong - 1) / perLong;
    }

    public int get(Longs longs, int index, int bits) {
        int perLong = Long.SIZE / bits;
        int offset = index % perLong * bits;
        return (int) ((longs.at(index / perLong) >>> offset) & ((1L << bits) - 1));
    }

    public void unpack(Longs longs, int bits, int[] destination, int entries) {
        int perLong = Long.SIZE / bits;
        long mask = (1L << bits) - 1;
        int index = 0;
        for (int at = 0; index < entries; at++) {
            long value = longs.at(at);
            int stop = Math.min(index + perLong, entries);
            while (index < stop) {
                destination[index++] = (int) (value & mask);
                value >>>= bits;
            }
        }
    }

    public void set(long[] longs, int index, int bits, int value) {
        int perLong = Long.SIZE / bits;
        int offset = index % perLong * bits;
        long mask = (1L << bits) - 1;
        int at = index / perLong;
        longs[at] = (longs[at] & ~(mask << offset)) | ((value & mask) << offset);
    }
}
