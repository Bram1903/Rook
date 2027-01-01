/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.container;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.value.data.PotDecorations;

// from 26.3 each side, back, left, right and front, is a flag and then a template, and no template is plain
public final class PotSidesCodec implements Codec<PotDecorations> {
    private static final int SIDES = 4;

    private final NullableCodec<ItemStack> side;

    public PotSidesCodec(Codec<ItemStack> template) {
        this.side = new OptionalValueCodec<>(template);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = index;
        for (int read = 0; read < SIDES && at >= 0; read++) {
            at = side.skip(buffer, at, end);
        }
        return at;
    }

    @Override
    public PotDecorations decode(Buffer buffer, int index) {
        int leftAt = side.skip(buffer, index, buffer.length());
        int rightAt = side.skip(buffer, leftAt, buffer.length());
        int frontAt = side.skip(buffer, rightAt, buffer.length());
        return new PotDecorations(
                side.decode(buffer, index),
                side.decode(buffer, leftAt),
                side.decode(buffer, rightAt),
                side.decode(buffer, frontAt));
    }

    @Override
    public int encode(Buffer buffer, int index, PotDecorations value) {
        int at = side.encode(buffer, index, value.back());
        at = side.encode(buffer, at, value.left());
        at = side.encode(buffer, at, value.right());
        return side.encode(buffer, at, value.front());
    }
}
