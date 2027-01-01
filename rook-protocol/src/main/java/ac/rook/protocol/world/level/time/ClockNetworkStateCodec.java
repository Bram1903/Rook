/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.time;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarLongCodec;
import ac.rook.protocol.world.level.ClockNetworkState;

public final class ClockNetworkStateCodec implements Codec<ClockNetworkState> {
    private static final NumberCodec TOTAL_TICKS = new VarLongCodec();
    private static final int FLOATS = 2 * Float.BYTES;

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = TOTAL_TICKS.skip(buffer, index, end);
        return at < 0 || end - at < FLOATS ? -1 : at + FLOATS;
    }

    @Override
    public ClockNetworkState decode(Buffer buffer, int index) {
        int at = TOTAL_TICKS.skip(buffer, index, buffer.length());
        return new ClockNetworkState(
                TOTAL_TICKS.decode(buffer, index),
                Float.intBitsToFloat(buffer.intAt(at)),
                Float.intBitsToFloat(buffer.intAt(at + Float.BYTES)));
    }

    @Override
    public int encode(Buffer buffer, int index, ClockNetworkState value) {
        int at = TOTAL_TICKS.encode(buffer, index, value.totalTicks());
        buffer.putInt(at, Float.floatToRawIntBits(value.partialTick()));
        buffer.putInt(at + Float.BYTES, Float.floatToRawIntBits(value.rate()));
        return at + FLOATS;
    }
}
