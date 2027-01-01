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

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public final class ContainerPacker {
    private static final NumberCodec VAR_INT = new VarIntCodec();

    private final ContainerRules rules;
    private final int globalBits;

    public ContainerPacker(ContainerRules rules, int globalBits) {
        this.rules = rules;
        this.globalBits = globalBits;
    }

    public int axisSize() {
        return rules.axisSize();
    }

    public int entries() {
        return rules.entries();
    }

    public PackedContainer pack(int[] ids) {
        Map<Integer, Integer> indexes = new HashMap<>();
        int[] order = new int[ids.length + 1];
        for (int id : ids) {
            if (!indexes.containsKey(id)) {
                order[indexes.size()] = id;
                indexes.put(id, indexes.size());
            }
        }
        int bits = rules.bitsFor(indexes.size(), globalBits);
        ContainerKind kind = bits == ContainerRules.NO_BITS ? ContainerKind.SINGLE : rules.kind(bits);
        int[] palette = kind == ContainerKind.GLOBAL ? new int[0] : Arrays.copyOf(order, indexes.size());
        long[] longs = new long[bits == 0 ? 0 : rules.packing().length(rules.entries(), bits)];
        if (bits != 0) {
            for (int index = 0; index < ids.length; index++) {
                int number = kind == ContainerKind.GLOBAL ? ids[index] : indexes.getOrDefault(ids[index], 0);
                if (number < 0 || (bits < Integer.SIZE && number >= (1 << bits))) {
                    throw new IllegalArgumentException("Cannot fit id " + number + " in " + bits + " bits");
                }
                rules.packing().set(longs, index, bits, number);
            }
        }
        return new PackedContainer(kind, rules.paletteKind(kind, bits), bits, palette, longs);
    }

    public int indexAt(PackedContainer packed, int index) {
        if (packed.bits() == 0) {
            return 0;
        }
        return rules.packing().get(packed, index, packed.bits());
    }

    public int encodeSingle(Buffer buffer, int index, int id) {
        return encode(
                buffer,
                index,
                new PackedContainer(
                        ContainerKind.SINGLE,
                        PalettedContainer.PaletteKind.SINGLE_VALUE,
                        ContainerRules.NO_BITS,
                        new int[] {id},
                        new long[0]));
    }

    public int encode(Buffer buffer, int index, PackedContainer packed) {
        buffer.putByte(index, packed.bits());
        int at = index + Byte.BYTES;
        switch (packed.kind()) {
            case SINGLE -> at = VAR_INT.encode(buffer, at, packed.palette()[0]);
            case PALETTE -> {
                at = VAR_INT.encode(buffer, at, packed.palette().length);
                for (int id : packed.palette()) {
                    at = VAR_INT.encode(buffer, at, id);
                }
            }
            case GLOBAL -> {}
        }
        if (rules.longCountSent()) {
            at = VAR_INT.encode(buffer, at, packed.longs().length);
        }
        for (long next : packed.longs()) {
            buffer.putLong(at, next);
            at += Long.BYTES;
        }
        return at;
    }
}
