/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.clientbound;

import ac.rook.protocol.codec.collection.ByteArrayCodec;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;

public final class StoreCookie extends ClientboundPacket {
    public static final int MAX_BYTES = 5_120;
    private static final ObjectField<Identifier> KEY = new ObjectField<>(0);
    private static final ObjectField<byte[]> PAYLOAD = new ObjectField<>(1);

    public StoreCookie(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4, KEY.as(new IdentifierCodecByProtocol()), PAYLOAD.as(new ByteArrayCodec(MAX_BYTES)));
    }

    public void payload(byte[] payload) {
        values.set(PAYLOAD, payload.clone());
    }
}
