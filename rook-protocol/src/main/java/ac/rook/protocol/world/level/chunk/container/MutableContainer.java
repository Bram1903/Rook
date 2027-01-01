/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.container;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.world.level.chunk.PalettedContainer;
import ac.rook.protocol.world.level.chunk.container.value.ValueIds;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Objects;

public final class MutableContainer<T> implements PalettedContainer<T> {
    private final ContainerPacker packer;
    private final ValueIds<T> ids;
    private final int[] values;
    private @Nullable PackedContainer packed;
    private @Nullable PlaceListener listener;

    private MutableContainer(ContainerPacker packer, ValueIds<T> ids, int[] values, @Nullable PackedContainer packed) {
        this.packer = packer;
        this.ids = ids;
        this.values = values;
        this.packed = packed;
    }

    public static <T> MutableContainer<T> copyOf(PalettedContainer<T> sent, ContainerPacker packer, ValueIds<T> ids) {
        int[] values = new int[sent.size()];
        sent.copyIds(values);
        int[] palette = new int[sent.paletteSize()];
        sent.copyPaletteIds(palette);
        long[] longs = new long[sent.storageLength()];
        sent.copyStorage(longs);
        PackedContainer packed =
                new PackedContainer(kindOf(sent.paletteKind()), sent.paletteKind(), sent.bits(), palette, longs);
        return new MutableContainer<>(packer, ids, values, packed);
    }

    public static <T> MutableContainer<T> filled(ContainerPacker packer, ValueIds<T> ids, int id) {
        int[] values = new int[packer.entries()];
        Arrays.fill(values, id);
        return new MutableContainer<>(packer, ids, values, null);
    }

    private static ContainerKind kindOf(PaletteKind kind) {
        if (kind.equals(PaletteKind.SINGLE_VALUE)) {
            return ContainerKind.SINGLE;
        }
        return kind.equals(PaletteKind.GLOBAL) ? ContainerKind.GLOBAL : ContainerKind.PALETTE;
    }

    public ValueIds<T> ids() {
        return ids;
    }

    public MutableContainer<T> in(ContainerPacker packer, ValueIds<T> target) {
        MutableContainer<T> written = filled(packer, target, Math.max(target.idOf(target.fallback()), 0));
        written.copyFrom(this);
        return written;
    }

    // from 26.4 each block has its biome, so a cell of four blocks before it takes the one of its lowest corner
    public void copyFrom(PalettedContainer<T> from) {
        int edge = axisSize();
        int fromEdge = 1 << Integer.numberOfTrailingZeros(from.size()) / 3;
        T last = from.get(0, 0, 0);
        int id = known(ids.copyOf(last));
        for (int y = 0; y < edge; y++) {
            for (int z = 0; z < edge; z++) {
                for (int x = 0; x < edge; x++) {
                    T value = from.get(x * fromEdge / edge, y * fromEdge / edge, z * fromEdge / edge);
                    if (value != last) {
                        last = value;
                        id = known(ids.copyOf(value));
                    }
                    id(x, y, z, id);
                }
            }
        }
    }

    public void listener(PlaceListener listener) {
        this.listener = listener;
    }

    public int encode(Buffer buffer, int index) {
        return packer.encode(buffer, index, packed());
    }

    @Override
    public int size() {
        return values.length;
    }

    public int axisSize() {
        return packer.axisSize();
    }

    @Override
    public T get(int x, int y, int z) {
        return valueOf(values[index(x, y, z)]);
    }

    @Override
    public void set(int x, int y, int z, T value) {
        id(x, y, z, known(value));
    }

    private int known(T value) {
        int id = ids.idOf(value);
        if (id < 0) {
            throw new IllegalArgumentException("No id for " + value + " in this release");
        }
        return id;
    }

    @Override
    public void id(int x, int y, int z, int id) {
        int index = index(x, y, z);
        int old = values[index];
        if (old == id) {
            return;
        }
        values[index] = id;
        packed = null;
        if (listener != null) {
            listener.changed(old, id);
        }
    }

    @Override
    public void copyIds(int[] destination) {
        check(destination.length, values.length);
        System.arraycopy(values, 0, destination, 0, values.length);
    }

    @Override
    public void copyIndexes(int[] destination) {
        check(destination.length, values.length);
        PackedContainer packed = packed();
        for (int index = 0; index < values.length; index++) {
            destination[index] = packer.indexAt(packed, index);
        }
    }

    @Override
    public PaletteKind paletteKind() {
        return packed().paletteKind();
    }

    @Override
    public int paletteSize() {
        return packed().palette().length;
    }

    @Override
    public void copyPaletteIds(int[] destination) {
        int[] palette = packed().palette();
        check(destination.length, palette.length);
        System.arraycopy(palette, 0, destination, 0, palette.length);
    }

    @Override
    public int bits() {
        return packed().bits();
    }

    @Override
    public int storageLength() {
        return packed().longs().length;
    }

    @Override
    public void copyStorage(long[] destination) {
        long[] longs = packed().longs();
        check(destination.length, longs.length);
        System.arraycopy(longs, 0, destination, 0, longs.length);
    }

    private PackedContainer packed() {
        PackedContainer known = packed;
        if (known == null) {
            known = packer.pack(values);
            packed = known;
        }
        return known;
    }

    private T valueOf(int id) {
        T value = ids.byId(id);
        if (value != null) {
            return value;
        }
        throw new IllegalStateException("Unknown id " + id + " in this release");
    }

    private int index(int x, int y, int z) {
        int size = packer.axisSize();
        Objects.checkIndex(x, size);
        Objects.checkIndex(y, size);
        Objects.checkIndex(z, size);
        return (y * size + z) * size + x;
    }

    private static void check(int length, int needed) {
        if (length < needed) {
            throw new IllegalArgumentException("Expected an array of at least " + needed + " but got " + length);
        }
    }
}
