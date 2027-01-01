/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.use;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.floating.FloatCodec;

public final class UseEffectsCodec implements Codec<UseEffects> {
    private static final Codec<Boolean> FLAG = BoxedCodec.ofBoolean(new BooleanCodec());
    private static final Codec<Float> SPEED = BoxedCodec.ofFloat(new FloatCodec());
    private static final int SIZE = 2 + Float.BYTES;

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return end - index >= SIZE ? index + SIZE : -1;
    }

    @Override
    public UseEffects decode(Buffer buffer, int index) {
        return new UseEffects(
                FLAG.decode(buffer, index), FLAG.decode(buffer, index + 1), SPEED.decode(buffer, index + 2));
    }

    @Override
    public int encode(Buffer buffer, int index, UseEffects value) {
        int at = FLAG.encode(buffer, index, value.canSprint());
        at = FLAG.encode(buffer, at, value.interactVibrations());
        return SPEED.encode(buffer, at, value.speedMultiplier());
    }
}
