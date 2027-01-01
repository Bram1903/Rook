/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.login.serverbound;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.UuidCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public final class ServerboundHello extends ServerboundPacket {
    private static final ObjectField<String> NAME = new ObjectField<>(0);
    private static final NullableField<UUID> PROFILE_ID = new NullableField<>(2);
    private static final int MAX_NAME_CHARACTERS = 16;

    public ServerboundHello(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec name = NAME.as(new StringCodec(MAX_NAME_CHARACTERS));
        UuidCodec uuid = new UuidCodec();
        codecs.from(Release.V1_21_4, name, PROFILE_ID.as(uuid));
    }

    public void name(String name) {
        values.set(NAME, name);
    }

    public void profileId(@Nullable UUID profileId) {
        values.set(PROFILE_ID, profileId);
    }
}
