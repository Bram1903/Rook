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

public final class SetEntityLink extends ClientboundPacket {
    private static final IntField SOURCE_ID = new IntField(0);
    private static final IntField DESTINATION_ID = new IntField(1);

    public SetEntityLink(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec sourceId = SOURCE_ID.asInt();
        FieldCodec destinationId = DESTINATION_ID.asInt();
        codecs.from(Release.V1_21_4, sourceId, destinationId);
    }

    public int sourceId() {
        return values.intAt(SOURCE_ID);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(SOURCE_ID);
        ids.mapOptional(DESTINATION_ID);
    }
}
