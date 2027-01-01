/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.clientbound.pack;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.UuidCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

import java.util.UUID;

public final class ResourcePackPush extends ClientboundPacket {
    private static final ObjectField<UUID> ID = new ObjectField<>(0);
    private static final ObjectField<String> URL = new ObjectField<>(1);
    private static final ObjectField<String> HASH = new ObjectField<>(2);
    private static final BooleanField REQUIRED = new BooleanField(3);
    private static final NullableField<Text> PROMPT = new NullableField<>(4);

    public ResourcePackPush(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4,
                ID.as(new UuidCodec()),
                URL.as(new StringCodec()),
                HASH.as(new StringCodec(40)),
                REQUIRED.asBoolean(),
                PROMPT.asOptional(new TextCodecByProtocol()));
    }
}
