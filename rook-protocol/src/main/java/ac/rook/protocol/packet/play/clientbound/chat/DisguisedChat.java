/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.chat;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.chat.type.ChatTypeBound;
import ac.rook.protocol.chat.type.codec.ChatTypeBoundCodecByProtocol;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class DisguisedChat extends ClientboundPacket {
    private static final ObjectField<Text> MESSAGE = new ObjectField<>(0);
    private static final ObjectField<ChatTypeBound> CHAT_TYPE = new ObjectField<>(1);

    public DisguisedChat(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4,
                MESSAGE.as(new TextCodecByProtocol()),
                CHAT_TYPE.as(new ChatTypeBoundCodecByProtocol()));
    }

    public Text message() {
        return values.objectAt(MESSAGE);
    }

    public void message(Text message) {
        values.set(MESSAGE, message);
    }

    public ChatTypeBound chatType() {
        return values.objectAt(CHAT_TYPE);
    }

    public void chatType(ChatTypeBound chatType) {
        values.set(CHAT_TYPE, chatType);
    }
}
