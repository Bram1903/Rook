/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.geometry.position;

public record SectionPosition(int x, int y, int z) {
    public int minBlockX() {
        return x << 4;
    }

    public int minBlockY() {
        return y << 4;
    }

    public int minBlockZ() {
        return z << 4;
    }
}
