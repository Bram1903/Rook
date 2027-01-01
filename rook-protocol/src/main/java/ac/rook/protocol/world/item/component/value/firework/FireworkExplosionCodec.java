/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.firework;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.util.List;

public final class FireworkExplosionCodec implements Codec<FireworkExplosion> {
    private static final Codec<Boolean> FLAG = BoxedCodec.ofBoolean(new BooleanCodec());

    private final Codec<FireworkExplosion.Shape> shape =
            new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, new FireworkShapes().shapes());
    private final ListCodec<Integer> colors = new ListCodec<>(BoxedCodec.ofInt(new IntCodec()));

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = shape.skip(buffer, index, end);
        at = at < 0 ? -1 : colors.skip(buffer, at, end);
        at = at < 0 ? -1 : colors.skip(buffer, at, end);
        at = at < 0 ? -1 : FLAG.skip(buffer, at, end);
        return at < 0 ? -1 : FLAG.skip(buffer, at, end);
    }

    @Override
    public FireworkExplosion decode(Buffer buffer, int index) {
        FireworkExplosion.Shape readShape = shape.decode(buffer, index);
        int at = shape.skip(buffer, index, buffer.length());
        List<Integer> readColors = colors.decode(buffer, at);
        at = colors.skip(buffer, at, buffer.length());
        List<Integer> readFadeColors = colors.decode(buffer, at);
        at = colors.skip(buffer, at, buffer.length());
        return new FireworkExplosion(
                readShape, readColors, readFadeColors, FLAG.decode(buffer, at), FLAG.decode(buffer, at + 1));
    }

    @Override
    public int encode(Buffer buffer, int index, FireworkExplosion value) {
        int at = shape.encode(buffer, index, value.shape());
        at = colors.encode(buffer, at, value.colors());
        at = colors.encode(buffer, at, value.fadeColors());
        at = FLAG.encode(buffer, at, value.hasTrail());
        return FLAG.encode(buffer, at, value.hasTwinkle());
    }
}
