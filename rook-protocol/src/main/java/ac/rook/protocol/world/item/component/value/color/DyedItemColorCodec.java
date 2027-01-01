/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.color;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.signed.IntCodec;

public final class DyedItemColorCodec implements Codec<DyedItemColor> {
    private static final NumberCodec RGB = new IntCodec();
    private static final NumberCodec FLAG = new BooleanCodec();

    private final boolean flagged;

    // through 1.21.4 a flag that the tooltip shows the colour follows it
    public DyedItemColorCodec(boolean flagged) {
        this.flagged = flagged;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = RGB.skip(buffer, index, end);
        return at < 0 || !flagged ? at : FLAG.skip(buffer, at, end);
    }

    @Override
    public DyedItemColor decode(Buffer buffer, int index) {
        DyedItemColor color = DyedItemColor.of((int) RGB.decode(buffer, index));
        return flagged ? color.withShowInTooltip(FLAG.decode(buffer, index + Integer.BYTES) != 0) : color;
    }

    @Override
    public int encode(Buffer buffer, int index, DyedItemColor value) {
        int at = RGB.encode(buffer, index, value.rgb());
        return flagged ? FLAG.encode(buffer, at, value.showInTooltip() ? 1 : 0) : at;
    }
}
