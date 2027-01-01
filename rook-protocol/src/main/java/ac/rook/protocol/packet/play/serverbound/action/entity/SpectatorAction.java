/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.action.entity;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.optional.OptionalIntCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;

public final class SpectatorAction extends ServerboundPacket {
    private static final NullableField<Integer> ENTITY_ID = new NullableField<>(0);

    public SpectatorAction(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V26_2, ENTITY_ID.asNullable(new OptionalIntCodec()));
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.mapOptional(ENTITY_ID);
    }
}
