/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.core.world.block.BlockKinds;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

// PalettedContainer. A shared section is never written, a player changes a copy with no palette
public final class Section {

    public static final int UNKNOWN = 0xFFFF; // above the ids of every release
    static final int BLOCKS = 4096;
    private static final int COPY_BITS = 16;
    private static final long[] SINGLE_VALUE = new long[1]; // ZeroBitStorage

    private final int @Nullable [] palette;
    private final long[] storage;
    private final int bits;
    private final long mask;
    private final int valuesPerLong;
    // SimpleBitStorage.cellIndex. Below 4,096 a reciprocal rounded up is exact
    private final long divideMul;

    @Getter
    private final boolean shared;

    private int kinds;
    private int unknownBlocks;

    private Section(int @Nullable [] palette, long[] storage, int bits, boolean shared) {
        this.palette = palette;
        this.storage = storage;
        this.bits = bits;
        this.mask = (1L << bits) - 1;
        this.valuesPerLong = bits == 0 ? 1 : Long.SIZE / bits;
        this.divideMul = bits == 0 ? 0 : Math.ceilDiv(1L << 32, valuesPerLong);
        this.shared = shared;
    }

    static Section shared(int @Nullable [] palette, long[] storage, int bits, BlockKinds blockKinds) {
        Section section = new Section(palette, bits == 0 ? SINGLE_VALUE : storage, bits, true);
        if (palette != null) {
            for (int stateId : palette) {
                section.addKinds(stateId, blockKinds);
            }
        } else {
            for (int index = 0; index < BLOCKS; index++) {
                section.addKinds(section.stateId(index), blockKinds);
            }
        }
        return section;
    }

    public int stateId(int x, int y, int z) {
        return stateId((y & 15) << 8 | (z & 15) << 4 | x & 15);
    }

    // PalettedContainer.get, SimpleBitStorage.get
    private int stateId(int index) {
        int cell = (int) (index * divideMul >>> 32);
        int value = (int) (storage[cell] >>> (index - cell * valuesPerLong) * bits & mask);
        return palette == null ? value : palette[value];
    }

    // PalettedContainer.maybeHas
    public boolean maybeHas(int kinds) {
        return (this.kinds & kinds) != 0;
    }

    public boolean hasUnknown() {
        return unknownBlocks > 0;
    }

    public Section copy() {
        Section copy = new Section(null, new long[BLOCKS * COPY_BITS / Long.SIZE], COPY_BITS, false);
        for (int index = 0; index < BLOCKS; index++) {
            copy.set(index, stateId(index));
        }
        copy.kinds = kinds;
        copy.unknownBlocks = unknownBlocks;
        return copy;
    }

    public void set(int x, int y, int z, int stateId, BlockKinds blockKinds) {
        int index = (y & 15) << 8 | (z & 15) << 4 | x & 15;
        unknownBlocks += (stateId == UNKNOWN ? 1 : 0) - (stateId(index) == UNKNOWN ? 1 : 0);
        set(index, stateId);
        if (stateId != UNKNOWN) {
            addKinds(stateId, blockKinds);
        }
    }

    boolean matches(int bits, int @Nullable [] palette, int paletteSize, long[] storage, int storageLength) {
        if (this.bits != bits || (this.palette == null) != (palette == null)) {
            return false;
        }
        boolean samePalette = palette == null
                || this.palette.length == paletteSize
                        && Arrays.equals(this.palette, 0, paletteSize, palette, 0, paletteSize);
        return samePalette
                && (bits == 0
                        || this.storage.length == storageLength
                                && Arrays.equals(this.storage, 0, storageLength, storage, 0, storageLength));
    }

    private void addKinds(int stateId, BlockKinds blockKinds) {
        kinds |= blockKinds.kinds(stateId);
    }

    private void set(int index, int stateId) {
        int cell = index / valuesPerLong;
        int shift = (index - cell * valuesPerLong) * bits;
        storage[cell] = storage[cell] & ~(mask << shift) | (stateId & mask) << shift;
    }
}
