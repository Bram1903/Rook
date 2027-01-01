/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.spawn;

import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.codec.collection.IntListCodec;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;

public final class RemoveEntities extends ClientboundPacket {
    public static final ObjectField<IntList> ENTITY_IDS = new ObjectField<>(0);

    public RemoveEntities(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ENTITY_IDS.as(new IntListCodec()));
    }

    public IntList entityIds() {
        return values.objectAt(ENTITY_IDS);
    }

    public void entityIds(IntList entityIds) {
        values.set(ENTITY_IDS, entityIds);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(ENTITY_IDS);
    }
}
