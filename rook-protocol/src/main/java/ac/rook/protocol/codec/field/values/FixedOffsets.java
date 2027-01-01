/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.values;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.field.codec.FieldCodec;

public final class FixedOffsets {
    private final int[] offsets;
    private final int positions;
    private final int size;
    private final boolean every;

    public FixedOffsets(FieldCodec[] fieldCodecs) {
        int positions = 0;
        while (positions < fieldCodecs.length && fieldCodecs[positions].fixedSize() != Codec.NO_FIXED_SIZE) {
            positions++;
        }
        int[] offsets = new int[positions + 1];
        for (int position = 0; position < positions; position++) {
            offsets[position + 1] = offsets[position] + fieldCodecs[position].fixedSize();
        }

        this.offsets = offsets;
        this.positions = positions;
        this.size = offsets[positions];
        this.every = positions == fieldCodecs.length;
    }

    boolean whole(int length) {
        return every && length == size;
    }

    int start(int position, int start, int end) {
        return position < positions && end - start >= size ? start + offsets[position] : -1;
    }

    int fill(int[] walked, int end) {
        int start = walked[0];
        if (positions == 0 || end - start < size) {
            return 1;
        }
        for (int position = 1; position < offsets.length; position++) {
            walked[position] = start + offsets[position];
        }
        return offsets.length;
    }
}
