/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.constant;

public enum OutOfBounds {
    REJECT,
    WRAP,
    REMAINDER,
    ZERO,
    CLAMP;

    int index(long id, int size) {
        if (id >= 0 && id < size) {
            return (int) id;
        }
        return switch (this) {
            case REJECT -> -1;
            case WRAP -> (int) Math.floorMod(id, (long) size);
            case REMAINDER -> id < 0 ? -1 : (int) (id % size);
            case ZERO -> 0;
            case CLAMP -> id < 0 ? 0 : size - 1;
        };
    }
}
