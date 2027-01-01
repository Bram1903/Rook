/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.codec.flag;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.unsigned.UnsignedByteCodec;

public final class FlagsFieldCodec implements FieldCodec {
    private static final NumberCodec UNSIGNED_BYTE = new UnsignedByteCodec();

    private final int firstBit;
    private final int[] flags;
    private final long fields;

    public FlagsFieldCodec(BooleanField... flags) {
        this(0, flags);
    }

    public FlagsFieldCodec(int firstBit, BooleanField... flags) {
        if (firstBit < 0 || firstBit + flags.length > Byte.SIZE) {
            throw new IllegalArgumentException("Expected at most " + Byte.SIZE + " flags in a byte but got "
                    + flags.length + " from bit " + firstBit);
        }
        int[] indexes = new int[flags.length];
        long fields = 0;
        for (int bit = 0; bit < flags.length; bit++) {
            indexes[bit] = flags[bit].index();
            fields |= flags[bit].bit();
        }

        this.firstBit = firstBit;
        this.flags = indexes;
        this.fields = fields;
    }

    @Override
    public long fields() {
        return fields;
    }

    @Override
    public int fixedSize() {
        return UNSIGNED_BYTE.fixedSize();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return UNSIGNED_BYTE.skip(buffer, index, end);
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        long bits = UNSIGNED_BYTE.decode(buffer, index);
        for (int bit = 0; bit < flags.length; bit++) {
            values.storeNumber(flags[bit], (bits >>> (firstBit + bit)) & 1);
        }
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        long bits = 0;
        for (int bit = 0; bit < flags.length; bit++) {
            if (values.number(flags[bit]) != 0) {
                bits |= 1L << (firstBit + bit);
            }
        }
        return UNSIGNED_BYTE.encode(buffer, index, bits);
    }
}
