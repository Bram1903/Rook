/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.inventory.screen;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;

public final class MountScreenOpen extends ClientboundPacket {
    private static final IntField CONTAINER_ID = new IntField(0);
    private static final IntField INVENTORY_COLUMNS = new IntField(1);
    private static final IntField ENTITY_ID = new IntField(2);

    public MountScreenOpen(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec inventoryColumns = INVENTORY_COLUMNS.asVarInt();
        FieldCodec entityId = ENTITY_ID.asInt();
        codecs.from(Release.V1_21_4, CONTAINER_ID.asVarInt(), inventoryColumns, entityId);
    }

    public int containerId() {
        return values.intAt(CONTAINER_ID);
    }

    public int entityId() {
        return values.intAt(ENTITY_ID);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(ENTITY_ID);
    }
}
