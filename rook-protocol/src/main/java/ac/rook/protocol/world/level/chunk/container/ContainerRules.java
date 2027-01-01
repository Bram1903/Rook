/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.container;

import ac.rook.protocol.world.level.chunk.PalettedContainer;
import ac.rook.protocol.world.level.chunk.storage.LongPacking;

import java.util.Objects;

public record ContainerRules(
        int axisBits, int smallestPaletteBits, int largestPaletteBits, boolean longCountSent, LongPacking packing) {

    public static final int NO_BITS = 0;
    public static final int LARGEST_LINEAR_BITS = 4;

    public int entries() {
        return 1 << (axisBits * 3);
    }

    public int axisSize() {
        return 1 << axisBits;
    }

    public ContainerKind kind(int sentBits) {
        if (sentBits == 0) {
            return ContainerKind.SINGLE;
        }
        if (sentBits >= 1 && sentBits <= largestPaletteBits) {
            return ContainerKind.PALETTE;
        }
        return ContainerKind.GLOBAL;
    }

    public int storageBits(int sentBits, int globalBits) {
        return switch (kind(sentBits)) {
            case SINGLE -> NO_BITS;
            case PALETTE -> Math.max(sentBits, smallestPaletteBits);
            case GLOBAL -> globalBits;
        };
    }

    public int bitsFor(int distinct, int globalBits) {
        if (distinct <= 1) {
            return NO_BITS;
        }
        int needed = Integer.SIZE - Integer.numberOfLeadingZeros(distinct - 1);
        if (needed > largestPaletteBits) {
            return globalBits;
        }
        return Math.max(needed, smallestPaletteBits);
    }

    public int checkedIndex(int x, int y, int z) {
        int size = axisSize();
        Objects.checkIndex(x, size);
        Objects.checkIndex(y, size);
        Objects.checkIndex(z, size);
        return (((y << axisBits) | z) << axisBits) | x;
    }

    public PalettedContainer.PaletteKind paletteKind(ContainerKind kind, int bits) {
        return switch (kind) {
            case SINGLE -> PalettedContainer.PaletteKind.SINGLE_VALUE;
            case PALETTE ->
                bits <= LARGEST_LINEAR_BITS
                        ? PalettedContainer.PaletteKind.LINEAR
                        : PalettedContainer.PaletteKind.HASH_MAP;
            case GLOBAL -> PalettedContainer.PaletteKind.GLOBAL;
        };
    }

    public void checkLength(int length, int needed) {
        if (length < needed) {
            throw new IllegalArgumentException("Expected an array of at least " + needed + " but got " + length);
        }
    }
}
