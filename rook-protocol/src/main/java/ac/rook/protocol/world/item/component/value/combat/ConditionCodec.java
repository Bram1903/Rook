/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.combat;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

final class ConditionCodec implements Codec<KineticWeapon.Condition> {
    private static final NumberCodec TICKS = new VarIntCodec();
    private static final NumberCodec FLOAT = new FloatCodec();
    private static final int SPEEDS = 2 * Float.BYTES;

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = TICKS.skip(buffer, index, end);
        return at < 0 || end - at < SPEEDS ? -1 : at + SPEEDS;
    }

    @Override
    public KineticWeapon.Condition decode(Buffer buffer, int index) {
        int at = TICKS.skip(buffer, index, buffer.length());
        return new KineticWeapon.Condition(
                (int) TICKS.decode(buffer, index),
                Float.intBitsToFloat((int) FLOAT.decode(buffer, at)),
                Float.intBitsToFloat((int) FLOAT.decode(buffer, at + Float.BYTES)));
    }

    @Override
    public int encode(Buffer buffer, int index, KineticWeapon.Condition value) {
        int at = TICKS.encode(buffer, index, value.maxDurationTicks());
        at = FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.minSpeed()));
        return FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.minRelativeSpeed()));
    }
}
