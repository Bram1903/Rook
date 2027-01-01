/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.type.codec;

import ac.rook.protocol.chat.type.ChatTypeDecoration;
import ac.rook.protocol.chat.type.ChatTypeDefinition;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;

public final class ChatTypeDefinitionCodec implements Codec<ChatTypeDefinition> {
    private final Codec<ChatTypeDecoration> decoration;

    public ChatTypeDefinitionCodec(Codec<ChatTypeDecoration> decoration) {
        this.decoration = decoration;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = decoration.skip(buffer, index, end);
        return at < 0 ? -1 : decoration.skip(buffer, at, end);
    }

    @Override
    public ChatTypeDefinition decode(Buffer buffer, int index) {
        int narration = decoration.skip(buffer, index, buffer.length());
        return new ChatTypeDefinition(decoration.decode(buffer, index), decoration.decode(buffer, narration));
    }

    @Override
    public int encode(Buffer buffer, int index, ChatTypeDefinition value) {
        return decoration.encode(buffer, decoration.encode(buffer, index, value.chat()), value.narration());
    }
}
