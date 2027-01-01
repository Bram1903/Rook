/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.setting;

record Threshold(int at, int every) implements RookThreshold {

    @Override
    public String toString() {
        return at == 0 ? "never" : "at " + at + (every == 0 ? "" : ", every " + every);
    }
}
