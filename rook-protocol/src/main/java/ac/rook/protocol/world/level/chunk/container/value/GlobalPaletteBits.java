/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.container.value;

public record GlobalPaletteBits(int blockStates, int biomes) {
    public static final GlobalPaletteBits NONE = new GlobalPaletteBits(0, 0);
}
