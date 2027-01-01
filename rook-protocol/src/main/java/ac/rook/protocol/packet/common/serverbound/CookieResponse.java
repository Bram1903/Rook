/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.serverbound;

import ac.rook.protocol.codec.collection.ByteArrayCodec;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.common.clientbound.StoreCookie;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

public final class CookieResponse extends ServerboundPacket {
    private static final ObjectField<Identifier> KEY = new ObjectField<>(0);
    private static final NullableField<byte[]> PAYLOAD = new NullableField<>(1);

    public CookieResponse(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4,
                KEY.as(new IdentifierCodecByProtocol()),
                PAYLOAD.asOptional(new ByteArrayCodec(StoreCookie.MAX_BYTES)));
    }

    public void payload(byte @Nullable [] payload) {
        values.set(PAYLOAD, payload == null ? null : payload.clone());
    }
}
