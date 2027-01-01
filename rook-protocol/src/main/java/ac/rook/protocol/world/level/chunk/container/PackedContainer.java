/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.container;

import ac.rook.protocol.world.level.chunk.PalettedContainer;
import ac.rook.protocol.world.level.chunk.storage.Longs;

public final class PackedContainer implements Longs {
    private final ContainerKind kind;
    private final PalettedContainer.PaletteKind paletteKind;
    private final int bits;
    private final int[] palette;
    private final long[] longs;

    public PackedContainer(
            ContainerKind kind, PalettedContainer.PaletteKind paletteKind, int bits, int[] palette, long[] longs) {
        this.kind = kind;
        this.paletteKind = paletteKind;
        this.bits = bits;
        this.palette = palette;
        this.longs = longs;
    }

    public ContainerKind kind() {
        return kind;
    }

    public PalettedContainer.PaletteKind paletteKind() {
        return paletteKind;
    }

    public int bits() {
        return bits;
    }

    public int[] palette() {
        return palette;
    }

    public long[] longs() {
        return longs;
    }

    @Override
    public long at(int index) {
        return longs[index];
    }
}
