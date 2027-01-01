/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.id;

// every id of a range once, in an order that looks random, and the place of an id in it. The size of the range is a
// power of two of at most 16 bits
final class ShuffledIds {

    private static final int HALF = 8;
    private static final int FACTOR = 0x9E35;
    private static final int INVERSE_FACTOR = inverse(FACTOR);

    private ShuffledIds() {}

    static int id(IdRange range, int first, int step, long place) {
        int mask = mask(range);
        int at = unmix(first - range.lowest(), mask) + step * (int) place;
        return range.lowest() + mix(at & mask, mask);
    }

    static int place(IdRange range, int first, int step, int id) {
        int mask = mask(range);
        int steps = unmix(id - range.lowest(), mask) - unmix(first - range.lowest(), mask);
        return steps * inverse(step) & mask;
    }

    private static int mask(IdRange range) {
        return (int) range.size() - 1;
    }

    private static int mix(int value, int mask) {
        int mixed = (value ^ value >>> HALF) * FACTOR & mask;
        return mixed ^ mixed >>> HALF;
    }

    private static int unmix(int value, int mask) {
        int mixed = (value ^ value >>> HALF) * INVERSE_FACTOR & mask;
        return mixed ^ mixed >>> HALF;
    }

    // of an odd number: their product is 1 in 32 bits, and each round doubles the bits that are right
    private static int inverse(int odd) {
        int inverse = odd;
        for (int bits = 3; bits < Integer.SIZE; bits *= 2) {
            inverse *= 2 - odd * inverse;
        }
        return inverse;
    }
}
