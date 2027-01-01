/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.core.world.block.BlockKinds;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.level.chunk.PalettedContainer;
import ac.rook.protocol.world.level.chunk.PalettedContainer.PaletteKind;

import java.util.Arrays;

// one a thread, reused by every chunk packet
final class SectionContents {

    private static final int NOT_SINGLE = -1;
    private static final long GOLDEN_RATIO = 0x9E3779B97F4A7C15L; // 2^64 divided by the golden ratio, SplittableRandom

    private int[] palette = new int[16];
    private long[] storage = new long[Section.BLOCKS / 4];
    private int bits;
    private int paletteSize;
    private int storageLength;
    private boolean global;

    void update(PalettedContainer<BlockState> states) {
        bits = states.bits();
        global = PaletteKind.GLOBAL.equals(states.paletteKind());
        paletteSize = states.paletteSize();
        if (palette.length < paletteSize) {
            palette = new int[paletteSize];
        }
        states.copyPaletteIds(palette);
        storageLength = states.storageLength();
        if (storage.length < storageLength) {
            storage = new long[storageLength];
        }
        states.copyStorage(storage);
        // SimpleBitStorage throws at another number of longs, and PalettedContainer reads index 0 everywhere
        if (bits > 0 && storageLength != Math.ceilDiv(Section.BLOCKS, Long.SIZE / bits)) {
            bits = 0;
            storageLength = 0;
        }
    }

    int singleValue() {
        if (bits > 0) {
            return NOT_SINGLE;
        }
        return global ? 0 : palette[0];
    }

    long hash() {
        long hash = bits * GOLDEN_RATIO + paletteSize;
        for (int index = 0; index < paletteSize; index++) {
            hash = mix(hash ^ palette[index]);
        }
        long first = hash;
        long second = hash + 1;
        long third = hash + 2;
        long fourth = hash + 3;
        int index = 0;
        for (; index + 4 <= storageLength; index += 4) {
            first = mix(first ^ storage[index]);
            second = mix(second ^ storage[index + 1]);
            third = mix(third ^ storage[index + 2]);
            fourth = mix(fourth ^ storage[index + 3]);
        }
        for (; index < storageLength; index++) {
            first = mix(first ^ storage[index]);
        }
        return mix(first ^ Long.rotateLeft(second, 17) ^ Long.rotateLeft(third, 31) ^ Long.rotateLeft(fourth, 47));
    }

    boolean sameAs(Section section) {
        return section.matches(bits, global ? null : palette, paletteSize, storage, storageLength);
    }

    Section toSection(BlockKinds kinds) {
        int[] ids = global ? null : Arrays.copyOf(palette, paletteSize);
        return Section.shared(ids, Arrays.copyOf(storage, storageLength), bits, kinds);
    }

    private static long mix(long value) {
        long mixed = value * GOLDEN_RATIO;
        return mixed ^ mixed >>> 32;
    }
}
