/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.action.entity;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;

public final class Attack extends ServerboundPacket {
    private static final IntField ENTITY_ID = new IntField(0);

    public Attack(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V26_1, ENTITY_ID.asVarInt());
    }

    public int entityId() {
        return values.intAt(ENTITY_ID);
    }

    public void entityId(int entityId) {
        values.set(ENTITY_ID, entityId);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(ENTITY_ID);
    }
}
