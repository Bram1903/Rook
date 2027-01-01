/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.chat;

import ac.rook.protocol.chat.signature.LastSeenMessages;
import ac.rook.protocol.chat.signature.LastSeenUpdateCodec;
import ac.rook.protocol.chat.signature.MessageSignature;
import ac.rook.protocol.chat.signature.MessageSignatureCodec;
import ac.rook.protocol.codec.field.LongField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.level.time.InstantCodec;

import java.time.Instant;

public final class ServerboundChat extends ServerboundPacket {
    private static final ObjectField<String> MESSAGE = new ObjectField<>(0);
    private static final NullableField<Instant> TIME_STAMP = new NullableField<>(1);
    private static final LongField SALT = new LongField(2);
    private static final NullableField<MessageSignature> SIGNATURE = new NullableField<>(3);
    private static final NullableField<LastSeenMessages> LAST_SEEN_MESSAGES = new NullableField<>(5);

    public ServerboundChat(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec message = MESSAGE.as(new StringCodec(256));
        FieldCodec timeStamp = TIME_STAMP.as(new InstantCodec());
        FieldCodec optionalSignature = SIGNATURE.asOptional(MessageSignatureCodec.fixed());
        codecs.from(
                Release.V1_21_4,
                message,
                timeStamp,
                SALT.asLong(),
                optionalSignature,
                LAST_SEEN_MESSAGES.as(new LastSeenUpdateCodec(false)));
        codecs.from(
                Release.V1_21_5,
                message,
                timeStamp,
                SALT.asLong(),
                optionalSignature,
                LAST_SEEN_MESSAGES.as(new LastSeenUpdateCodec(true)));
    }

    public void message(String message) {
        values.set(MESSAGE, message);
    }

    public void timeStamp(Instant timeStamp) {
        values.set(TIME_STAMP, timeStamp);
    }

    public void lastSeenMessages(LastSeenMessages lastSeenMessages) {
        values.set(LAST_SEEN_MESSAGES, lastSeenMessages);
    }

    public String message() {
        return values.objectAt(MESSAGE);
    }
}
