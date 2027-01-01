/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.inventory;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;

public final class PickItemFromEntity extends ServerboundPacket {
    private static final IntField ENTITY_ID = new IntField(0);
    private static final BooleanField INCLUDE_DATA = new BooleanField(1);

    public PickItemFromEntity(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ENTITY_ID.asVarInt(), INCLUDE_DATA.asBoolean());
    }

    public void entityId(int entityId) {
        values.set(ENTITY_ID, entityId);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(ENTITY_ID);
    }
}
