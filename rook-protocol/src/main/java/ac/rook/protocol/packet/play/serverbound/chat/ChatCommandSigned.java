/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.chat;

import ac.rook.protocol.chat.signature.ArgumentSignatures;
import ac.rook.protocol.chat.signature.ArgumentSignaturesCodec;
import ac.rook.protocol.chat.signature.LastSeenMessages;
import ac.rook.protocol.chat.signature.LastSeenUpdateCodec;
import ac.rook.protocol.chat.signature.MessageSignatureCodec;
import ac.rook.protocol.codec.field.LongField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.level.time.InstantCodec;

import java.time.Instant;

public final class ChatCommandSigned extends ServerboundPacket {
    private static final ObjectField<String> COMMAND = new ObjectField<>(0);
    private static final ObjectField<Instant> TIME_STAMP = new ObjectField<>(1);
    private static final LongField SALT = new LongField(2);
    private static final ObjectField<ArgumentSignatures> ARGUMENT_SIGNATURES = new ObjectField<>(3);
    private static final ObjectField<LastSeenMessages> LAST_SEEN_MESSAGES = new ObjectField<>(4);

    public ChatCommandSigned(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec command = COMMAND.as(new StringCodec());
        FieldCodec timeStamp = TIME_STAMP.as(new InstantCodec());
        FieldCodec signatures = ARGUMENT_SIGNATURES.as(new ArgumentSignaturesCodec(MessageSignatureCodec.fixed()));
        codecs.from(
                Release.V1_21_4,
                command,
                timeStamp,
                SALT.asLong(),
                signatures,
                LAST_SEEN_MESSAGES.as(new LastSeenUpdateCodec(false)));
        codecs.from(
                Release.V1_21_5,
                command,
                timeStamp,
                SALT.asLong(),
                signatures,
                LAST_SEEN_MESSAGES.as(new LastSeenUpdateCodec(true)));
    }

    public String command() {
        return values.objectAt(COMMAND);
    }

    public void command(String command) {
        values.set(COMMAND, command);
    }
}
