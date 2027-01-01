/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.blocking;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;

public final class ItemDamageFunctionCodec implements Codec<ItemDamageFunction> {
    private static final NumberCodec FLOAT = new FloatCodec();
    private static final int SIZE = 3 * Float.BYTES;

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index < SIZE ? -1 : index + SIZE;
    }

    @Override
    public ItemDamageFunction decode(Buffer buffer, int index) {
        return new ItemDamageFunction(
                floatAt(buffer, index), floatAt(buffer, index + Float.BYTES), floatAt(buffer, index + 2 * Float.BYTES));
    }

    @Override
    public int encode(Buffer buffer, int index, ItemDamageFunction value) {
        int at = FLOAT.encode(buffer, index, Float.floatToRawIntBits(value.threshold()));
        at = FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.base()));
        return FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.factor()));
    }

    private static float floatAt(Buffer buffer, int index) {
        return Float.intBitsToFloat((int) FLOAT.decode(buffer, index));
    }
}
