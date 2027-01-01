/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.link;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;

public final class TakeItemEntity extends ClientboundPacket {
    private static final IntField ITEM_ID = new IntField(0);
    private static final IntField PLAYER_ID = new IntField(1);
    private static final IntField AMOUNT = new IntField(2);

    public TakeItemEntity(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec itemId = ITEM_ID.asVarInt();
        FieldCodec playerId = PLAYER_ID.asVarInt();
        codecs.from(Release.V1_21_4, itemId, playerId, AMOUNT.asVarInt());
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(ITEM_ID);
        ids.map(PLAYER_ID);
    }
}
