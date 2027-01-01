/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.event;

import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;

public final class HurtAnimation extends EntityPacket {
    private static final FloatField YAW = new FloatField(1);

    public HurtAnimation(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ENTITY_ID.asVarInt(), YAW.asFloat());
    }
}
