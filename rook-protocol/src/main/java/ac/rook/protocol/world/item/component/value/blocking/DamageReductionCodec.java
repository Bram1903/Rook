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
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.damage.DamageType;

public final class DamageReductionCodec implements Codec<DamageReduction> {
    private static final NumberCodec FLOAT = new FloatCodec();

    private final NullableCodec<HolderSet<DamageType>> type;

    public DamageReductionCodec(Codec<HolderSet<DamageType>> type) {
        this.type = new OptionalValueCodec<>(type);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = FLOAT.skip(buffer, index, end);
        at = at < 0 ? -1 : type.skip(buffer, at, end);
        return at < 0 || end - at < 2 * Float.BYTES ? -1 : at + 2 * Float.BYTES;
    }

    @Override
    public DamageReduction decode(Buffer buffer, int index) {
        int typeAt = index + Float.BYTES;
        int baseAt = type.skip(buffer, typeAt, buffer.length());
        return new DamageReduction(
                floatAt(buffer, index),
                type.decode(buffer, typeAt),
                floatAt(buffer, baseAt),
                floatAt(buffer, baseAt + Float.BYTES));
    }

    @Override
    public int encode(Buffer buffer, int index, DamageReduction value) {
        int at = FLOAT.encode(buffer, index, Float.floatToRawIntBits(value.horizontalBlockingAngle()));
        at = type.encode(buffer, at, value.type());
        at = FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.base()));
        return FLOAT.encode(buffer, at, Float.floatToRawIntBits(value.factor()));
    }

    private static float floatAt(Buffer buffer, int index) {
        return Float.intBitsToFloat((int) FLOAT.decode(buffer, index));
    }
}
