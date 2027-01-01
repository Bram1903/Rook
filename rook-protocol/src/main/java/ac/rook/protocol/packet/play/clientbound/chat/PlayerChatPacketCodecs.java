/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.chat;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.chat.message.FilterMaskCodec;
import ac.rook.protocol.chat.signature.MessageSignatureCodec;
import ac.rook.protocol.chat.signature.PackedSignatureCodec;
import ac.rook.protocol.chat.type.codec.ChatTypeBoundCodecByProtocol;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.number.UuidCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.level.time.InstantCodec;

public final class PlayerChatPacketCodecs {
    private static final int MAX_CONTENT_CHARACTERS = 256;
    private static final int MAX_LAST_SEEN = 20;

    public void addTo(CodecsByRelease codecs) {
        CodecByProtocol<Text> text = new TextCodecByProtocol()::on;
        FieldCodec sender = PlayerChatFields.SENDER.as(new UuidCodec());
        FieldCodec content = PlayerChatFields.CONTENT.as(new StringCodec(MAX_CONTENT_CHARACTERS));
        FieldCodec timeStamp = PlayerChatFields.TIME_STAMP.as(new InstantCodec());
        FieldCodec salt = PlayerChatFields.SALT.asLong();
        FieldCodecByProtocol unsignedContent = PlayerChatFields.UNSIGNED_CONTENT.asOptional(text);
        FieldCodecByProtocol chatType = PlayerChatFields.CHAT_TYPE.as(new ChatTypeBoundCodecByProtocol());
        FieldCodec lastSeen = PlayerChatFields.LAST_SEEN.as(new ListCodec<>(new PackedSignatureCodec(), MAX_LAST_SEEN));
        FieldCodec signature = PlayerChatFields.SIGNATURE.asOptional(MessageSignatureCodec.fixed());
        FieldCodec filterMask = PlayerChatFields.FILTER_MASK.as(FilterMaskCodec.ofLongs());
        codecs.from(
                Release.V1_21_4,
                sender,
                PlayerChatFields.INDEX.asVarInt(),
                signature,
                content,
                timeStamp,
                salt,
                lastSeen,
                unsignedContent,
                filterMask,
                chatType);
        codecs.from(
                Release.V1_21_5,
                PlayerChatFields.GLOBAL_INDEX.asVarInt(),
                sender,
                PlayerChatFields.INDEX.asVarInt(),
                signature,
                content,
                timeStamp,
                salt,
                lastSeen,
                unsignedContent,
                filterMask,
                chatType);
        codecs.from(
                Release.V26_3,
                PlayerChatFields.GLOBAL_INDEX.asVarInt(),
                sender,
                PlayerChatFields.INDEX.asVarInt(),
                signature,
                content,
                timeStamp,
                salt,
                lastSeen,
                unsignedContent,
                PlayerChatFields.FILTER_MASK.as(FilterMaskCodec.ofBytes()),
                chatType);
    }
}
