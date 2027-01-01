/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.consume;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

public final class FoodCodec implements Codec<FoodProperties> {

    private static final NumberCodec NUTRITION = new VarIntCodec();
    private static final NumberCodec SATURATION = new FloatCodec();
    private static final NumberCodec CAN_ALWAYS_EAT = new BooleanCodec();

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int saturation = NUTRITION.skip(buffer, index, end);
        int canAlwaysEat = saturation < 0 ? -1 : SATURATION.skip(buffer, saturation, end);
        return canAlwaysEat < 0 ? -1 : CAN_ALWAYS_EAT.skip(buffer, canAlwaysEat, end);
    }

    @Override
    public FoodProperties decode(Buffer buffer, int index) {
        int saturation = NUTRITION.skip(buffer, index, buffer.length());
        return new FoodProperties(
                (int) NUTRITION.decode(buffer, index),
                Float.intBitsToFloat((int) SATURATION.decode(buffer, saturation)),
                CAN_ALWAYS_EAT.decode(buffer, saturation + Float.BYTES) != 0);
    }

    @Override
    public int encode(Buffer buffer, int index, FoodProperties value) {
        int at = NUTRITION.encode(buffer, index, value.nutrition());
        at = SATURATION.encode(buffer, at, Float.floatToRawIntBits(value.saturation()));
        return CAN_ALWAYS_EAT.encode(buffer, at, value.canAlwaysEat() ? 1 : 0);
    }
}
