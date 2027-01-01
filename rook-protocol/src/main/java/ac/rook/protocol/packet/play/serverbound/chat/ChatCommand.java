/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.chat;

import ac.rook.protocol.chat.signature.ArgumentSignatures;
import ac.rook.protocol.chat.signature.ArgumentSignaturesCodec;
import ac.rook.protocol.chat.signature.MessageSignatureCodec;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class ChatCommand extends ServerboundPacket {
    private static final ObjectField<String> COMMAND = new ObjectField<>(0);
    private static final NullableField<ArgumentSignatures> ARGUMENT_SIGNATURES = new NullableField<>(3);

    public ChatCommand(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec sized = ARGUMENT_SIGNATURES.as(new ArgumentSignaturesCodec(MessageSignatureCodec.sized()));
        codecs.from(Release.V1_21_4, COMMAND.as(new StringCodec()));
    }

    public String command() {
        return values.objectAt(COMMAND);
    }

    public void command(String command) {
        values.set(COMMAND, command);
    }
}
