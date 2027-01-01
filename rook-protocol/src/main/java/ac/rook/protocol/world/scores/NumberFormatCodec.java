/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.scores;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.world.scores.format.BlankFormat;
import ac.rook.protocol.world.scores.format.FixedFormat;
import ac.rook.protocol.world.scores.format.NumberFormat;
import ac.rook.protocol.world.scores.format.StyledFormat;

public final class NumberFormatCodec implements Codec<NumberFormat> {
    private static final NumberCodec TYPE = new VarIntCodec();
    private static final int BLANK = 0;
    private static final int STYLED = 1;
    private static final int FIXED = 2;

    private final Codec<Text> text;
    private final Codec<CompoundTag> style;

    public NumberFormatCodec(Codec<Text> text, Codec<CompoundTag> style) {
        this.text = text;
        this.style = style;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = TYPE.skip(buffer, index, end);
        if (next < 0) {
            return -1;
        }
        return switch ((int) TYPE.decode(buffer, index)) {
            case BLANK -> next;
            case STYLED -> style.skip(buffer, next, end);
            case FIXED -> text.skip(buffer, next, end);
            default -> -1;
        };
    }

    @Override
    public NumberFormat decode(Buffer buffer, int index) {
        int next = TYPE.skip(buffer, index, buffer.length());
        return switch ((int) TYPE.decode(buffer, index)) {
            case STYLED -> new StyledFormat(style.decode(buffer, next));
            case FIXED -> new FixedFormat(text.decode(buffer, next));
            default -> BlankFormat.INSTANCE;
        };
    }

    @Override
    public int encode(Buffer buffer, int index, NumberFormat value) {
        return switch (value) {
            case BlankFormat blank -> TYPE.encode(buffer, index, BLANK);
            case StyledFormat styled -> style.encode(buffer, TYPE.encode(buffer, index, STYLED), styled.style());
            case FixedFormat fixed -> text.encode(buffer, TYPE.encode(buffer, index, FIXED), fixed.value());
            default -> throw new IllegalArgumentException("Unknown number format " + value);
        };
    }
}
