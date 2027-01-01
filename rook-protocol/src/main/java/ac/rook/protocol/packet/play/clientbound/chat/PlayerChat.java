/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.chat;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.type.ChatTypeBound;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import org.jspecify.annotations.Nullable;

public final class PlayerChat extends ClientboundPacket {
    public PlayerChat(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        new PlayerChatPacketCodecs().addTo(codecs);
    }

    public @Nullable String content() {
        return values.nullableAt(PlayerChatFields.CONTENT);
    }

    // what the server shows in place of the signed content
    public @Nullable Text unsignedContent() {
        return values.nullableAt(PlayerChatFields.UNSIGNED_CONTENT);
    }

    public ChatTypeBound chatType() {
        return values.objectAt(PlayerChatFields.CHAT_TYPE);
    }
}
