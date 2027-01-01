/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.number;

import ac.rook.protocol.codec.Buffer;

public final class FlagBitsCodec implements NumberCodec {
    private final NumberCodec codec;
    private final int[] sentBits;

    public FlagBitsCodec(NumberCodec codec, int... sentBits) {
        this.codec = codec;
        this.sentBits = sentBits.clone();
    }

    @Override
    public int fixedSize() {
        return codec.fixedSize();
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return codec.skip(buffer, index, end);
    }

    @Override
    public long decode(Buffer buffer, int index) {
        long sent = codec.decode(buffer, index);
        long flags = 0;
        for (int flag = 0; flag < sentBits.length; flag++) {
            if ((sent & (1L << sentBits[flag])) != 0) {
                flags |= 1L << flag;
            }
        }
        return flags;
    }

    @Override
    public int encode(Buffer buffer, int index, long value) {
        long sent = 0;
        for (int flag = 0; flag < sentBits.length; flag++) {
            if ((value & (1L << flag)) != 0) {
                sent |= 1L << sentBits[flag];
            }
        }
        return codec.encode(buffer, index, sent);
    }
}
