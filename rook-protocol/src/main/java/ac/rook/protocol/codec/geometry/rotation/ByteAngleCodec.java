/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.geometry.rotation;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.number.NumberCodec;

public final class ByteAngleCodec implements NumberCodec {
    private static final float STEPS_PER_TURN = 256.0F;
    private static final float DEGREES_PER_TURN = 360.0F;

    @Override
    public int fixedSize() {
        return Byte.BYTES;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= Byte.BYTES ? index + Byte.BYTES : -1;
    }

    @Override
    public long decode(Buffer buffer, int index) {
        return Float.floatToRawIntBits(degrees(buffer.byteAt(index)));
    }

    @Override
    public int encode(Buffer buffer, int index, long value) {
        buffer.putByte(index, steps(Float.intBitsToFloat((int) value)));
        return index + Byte.BYTES;
    }

    static float degrees(byte steps) {
        return steps * DEGREES_PER_TURN / STEPS_PER_TURN;
    }

    static int steps(float degrees) {
        return (int) Math.floor(degrees * STEPS_PER_TURN / DEGREES_PER_TURN);
    }
}
