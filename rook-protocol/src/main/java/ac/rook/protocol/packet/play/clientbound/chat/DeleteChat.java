/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.chat;

import ac.rook.protocol.chat.signature.MessageSignature.Packed;
import ac.rook.protocol.chat.signature.PackedSignatureCodec;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class DeleteChat extends ClientboundPacket {
    private static final ObjectField<Packed> SIGNATURE = new ObjectField<>(0);

    public DeleteChat(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, SIGNATURE.as(new PackedSignatureCodec()));
    }
}
