/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.action.entity;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.UuidCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

import java.util.UUID;

public final class TeleportToEntity extends ServerboundPacket {
    private static final ObjectField<UUID> ENTITY_UUID = new ObjectField<>(0);

    public TeleportToEntity(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ENTITY_UUID.as(new UuidCodec()));
    }

    public void uuid(UUID uuid) {
        values.set(ENTITY_UUID, uuid);
    }
}
