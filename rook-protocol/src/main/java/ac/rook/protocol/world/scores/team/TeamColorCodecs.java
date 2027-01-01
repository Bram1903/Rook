/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.scores.team;

import ac.rook.protocol.chat.ChatFormatting;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;

import java.util.List;
import java.util.stream.Stream;

final class TeamColorCodecs {
    private static final List<ChatFormatting> COLORS = List.of(
            ChatFormatting.BLACK,
            ChatFormatting.DARK_BLUE,
            ChatFormatting.DARK_GREEN,
            ChatFormatting.DARK_AQUA,
            ChatFormatting.DARK_RED,
            ChatFormatting.DARK_PURPLE,
            ChatFormatting.GOLD,
            ChatFormatting.GRAY,
            ChatFormatting.DARK_GRAY,
            ChatFormatting.BLUE,
            ChatFormatting.GREEN,
            ChatFormatting.AQUA,
            ChatFormatting.RED,
            ChatFormatting.LIGHT_PURPLE,
            ChatFormatting.YELLOW,
            ChatFormatting.WHITE);
    private static final List<ChatFormatting> FORMATTINGS = Stream.concat(
                    COLORS.stream(),
                    Stream.of(
                            ChatFormatting.OBFUSCATED,
                            ChatFormatting.BOLD,
                            ChatFormatting.STRIKETHROUGH,
                            ChatFormatting.UNDERLINE,
                            ChatFormatting.ITALIC,
                            ChatFormatting.RESET))
            .toList();

    Codec<ChatFormatting> byFormattingId() {
        return new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, FORMATTINGS);
    }

    Codec<ChatFormatting> optionalColor() {
        return new OptionalColorCodec();
    }

    private static final class OptionalColorCodec implements Codec<ChatFormatting> {
        private final NullableCodec<ChatFormatting> color =
                new OptionalValueCodec<>(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, COLORS));

        @Override
        public int skip(Buffer buffer, int index, int end) {
            return color.skip(buffer, index, end);
        }

        @Override
        public ChatFormatting decode(Buffer buffer, int index) {
            ChatFormatting sent = color.decode(buffer, index);
            return sent == null ? ChatFormatting.RESET : sent;
        }

        @Override
        public int encode(Buffer buffer, int index, ChatFormatting value) {
            return color.encode(buffer, index, value == ChatFormatting.RESET ? null : value);
        }
    }
}
