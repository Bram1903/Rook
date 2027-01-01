/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.sign;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.FixedListCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.world.item.DyeColor;

import java.util.List;

public final class SignTextCodec implements Codec<SignText> {
    private static final int LINES = 4;
    private static final NumberCodec FLAG = new BooleanCodec();

    private final FixedListCodec<Text> messages;
    private final NullableCodec<List<Text>> filtered;
    private final Codec<DyeColor> color;

    public SignTextCodec(Codec<Text> text, Codec<DyeColor> color) {
        this.messages = new FixedListCodec<>(text, LINES);
        this.filtered = new OptionalValueCodec<>(messages);
        this.color = color;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = messages.skip(buffer, index, end);
        at = at < 0 ? -1 : filtered.skip(buffer, at, end);
        at = at < 0 ? -1 : color.skip(buffer, at, end);
        return at < 0 ? -1 : FLAG.skip(buffer, at, end);
    }

    // vanilla sends the filtered lines only where they differ, and reads none as the lines themselves
    @Override
    public SignText decode(Buffer buffer, int index) {
        List<Text> lines = messages.decode(buffer, index);
        int filteredAt = messages.skip(buffer, index, buffer.length());
        List<Text> filteredLines = filtered.decode(buffer, filteredAt);
        int colorAt = filtered.skip(buffer, filteredAt, buffer.length());
        return new SignText(
                lines,
                filteredLines == null ? lines : filteredLines,
                color.decode(buffer, colorAt),
                FLAG.decode(buffer, color.skip(buffer, colorAt, buffer.length())) != 0);
    }

    @Override
    public int encode(Buffer buffer, int index, SignText value) {
        int at = messages.encode(buffer, index, value.messages());
        boolean same = value.filteredMessages().equals(value.messages());
        at = filtered.encode(buffer, at, same ? null : value.filteredMessages());
        at = color.encode(buffer, at, value.color());
        return FLAG.encode(buffer, at, value.hasGlowingText() ? 1 : 0);
    }
}
