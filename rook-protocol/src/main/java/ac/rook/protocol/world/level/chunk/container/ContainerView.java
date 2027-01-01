/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.container;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.level.chunk.PalettedContainer;
import ac.rook.protocol.world.level.chunk.container.value.ValueIds;
import ac.rook.protocol.world.level.chunk.storage.Longs;

import java.util.Arrays;

public final class ContainerView<T> implements PalettedContainer<T>, Longs {
    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final int FIRST_PALETTE = 16;

    private final ContainerRules rules;
    private final ValueIds<T> ids;
    private int[] palette = new int[FIRST_PALETTE];
    private Buffer buffer;
    private ContainerKind kind = ContainerKind.GLOBAL;
    private int bits;
    private int paletteSize;
    private int longsStart;
    private int storageLength;
    private boolean discarded;

    public ContainerView(ContainerRules rules, ValueIds<T> ids, Buffer buffer) {
        this.rules = rules;
        this.ids = ids;
        this.buffer = buffer;
    }

    public int point(Buffer buffer, int index, int end) {
        this.buffer = buffer;
        if (end - index < Byte.BYTES) {
            return -1;
        }
        int sentBits = buffer.byteAt(index);
        int at = index + Byte.BYTES;
        kind = rules.kind(sentBits);
        bits = rules.storageBits(sentBits, ids.globalBits());
        at = switch (kind) {
            case SINGLE -> readPalette(buffer, at, end, 1);
            case PALETTE -> readPaletteCount(buffer, at, end);
            case GLOBAL -> {
                paletteSize = 0;
                yield at;
            }
        };
        return at < 0 ? -1 : readLongs(buffer, at, end);
    }

    private int readPaletteCount(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long count = VAR_INT.decode(buffer, index);
        boolean linear = bits <= ContainerRules.LARGEST_LINEAR_BITS;
        if (count < 0 || count > end - at || (linear && count > (1 << bits))) {
            return -1;
        }
        return readPalette(buffer, at, end, (int) count);
    }

    private int readPalette(Buffer buffer, int index, int end, int count) {
        if (palette.length < count) {
            palette = new int[Math.max(count, palette.length * 2)];
        }
        int at = index;
        for (int entry = 0; entry < count; entry++) {
            int next = VAR_INT.skip(buffer, at, end);
            if (next < 0) {
                return -1;
            }
            int id = (int) VAR_INT.decode(buffer, at);
            if (ids.byId(id) == null) {
                return -1;
            }
            palette[entry] = id;
            at = next;
        }
        paletteSize = count;
        return at;
    }

    // vanilla's client reads longs its storage cannot hold into an array it drops, so the storage keeps its zeros
    private int readLongs(Buffer buffer, int index, int end) {
        int expected = bits == 0 ? 0 : rules.packing().length(rules.entries(), bits);
        int at = index;
        int count = expected;
        if (rules.longCountSent()) {
            at = VAR_INT.skip(buffer, index, end);
            if (at < 0) {
                return -1;
            }
            long sent = VAR_INT.decode(buffer, index);
            if (sent < 0 || sent > (end - at) / Long.BYTES) {
                return -1;
            }
            count = (int) sent;
        } else if (count > (end - at) / Long.BYTES) {
            return -1;
        }
        longsStart = at;
        storageLength = count;
        discarded = count != expected;
        return at + count * Long.BYTES;
    }

    @Override
    public int size() {
        return rules.entries();
    }

    @Override
    public T get(int x, int y, int z) {
        return valueOf(idAt(rules.checkedIndex(x, y, z)));
    }

    @Override
    public void set(int x, int y, int z, T value) {
        throw readOnly();
    }

    @Override
    public void id(int x, int y, int z, int id) {
        throw readOnly();
    }

    @Override
    public void copyIds(int[] destination) {
        copyIndexes(destination);
        if (kind == ContainerKind.GLOBAL) {
            return;
        }
        int entries = rules.entries();
        for (int index = 0; index < entries; index++) {
            int packed = destination[index];
            destination[index] = paletteId(packed);
        }
    }

    @Override
    public void copyIndexes(int[] destination) {
        int entries = rules.entries();
        rules.checkLength(destination.length, entries);
        if (bits == 0 || discarded) {
            Arrays.fill(destination, 0, entries, 0);
            return;
        }
        rules.packing().unpack(this, bits, destination, entries);
    }

    @Override
    public PaletteKind paletteKind() {
        return rules.paletteKind(kind, bits);
    }

    @Override
    public int paletteSize() {
        return paletteSize;
    }

    @Override
    public void copyPaletteIds(int[] destination) {
        rules.checkLength(destination.length, paletteSize);
        System.arraycopy(palette, 0, destination, 0, paletteSize);
    }

    @Override
    public int bits() {
        return bits;
    }

    @Override
    public int storageLength() {
        return storageLength;
    }

    @Override
    public void copyStorage(long[] destination) {
        rules.checkLength(destination.length, storageLength);
        buffer.longsAt(longsStart, destination, storageLength);
    }

    @Override
    public long at(int index) {
        return buffer.longAt(longsStart + index * Long.BYTES);
    }

    public int indexAt(int index) {
        return bits == 0 || discarded ? 0 : rules.packing().get(this, index, bits);
    }

    public int idAt(int index) {
        int packed = indexAt(index);
        return kind == ContainerKind.GLOBAL ? packed : paletteId(packed);
    }

    private int paletteId(int packed) {
        if (packed < paletteSize) {
            return palette[packed];
        }
        throw new IllegalStateException("Expected a palette index below " + paletteSize + " but got " + packed);
    }

    private T valueOf(int id) {
        T value = ids.byId(id);
        if (value != null) {
            return value;
        }
        throw new IllegalStateException("Unknown id " + id + " in this release");
    }

    private static IllegalStateException readOnly() {
        return new IllegalStateException("Cannot change a container given to a sink");
    }
}
