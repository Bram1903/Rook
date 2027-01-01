/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.combat;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;

public final class AttackRangeCodec implements Codec<AttackRange> {
    private static final Codec<Float> FLOAT = BoxedCodec.ofFloat(new FloatCodec());
    private static final int PARTS = 6;

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= PARTS * Float.BYTES ? index + PARTS * Float.BYTES : -1;
    }

    @Override
    public AttackRange decode(Buffer buffer, int index) {
        return AttackRange.of(
                FLOAT.decode(buffer, index),
                FLOAT.decode(buffer, index + Float.BYTES),
                FLOAT.decode(buffer, index + 2 * Float.BYTES),
                FLOAT.decode(buffer, index + 3 * Float.BYTES),
                FLOAT.decode(buffer, index + 4 * Float.BYTES),
                FLOAT.decode(buffer, index + 5 * Float.BYTES));
    }

    @Override
    public int encode(Buffer buffer, int index, AttackRange value) {
        int at = FLOAT.encode(buffer, index, value.minReach());
        at = FLOAT.encode(buffer, at, value.maxReach());
        at = FLOAT.encode(buffer, at, value.minCreativeReach());
        at = FLOAT.encode(buffer, at, value.maxCreativeReach());
        at = FLOAT.encode(buffer, at, value.hitboxMargin());
        return FLOAT.encode(buffer, at, value.mobFactor());
    }
}
