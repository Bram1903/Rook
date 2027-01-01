/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.move;

import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class MoveEntityPosition extends MoveEntityDelta {
    public MoveEntityPosition(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ENTITY_ID.asVarInt(), DELTA.as(IN_ONE), ON_GROUND.asBoolean());
        codecs.from(Release.V26_3, ENTITY_ID.asVarInt(), stepped());
        codecs.from(Release.V26_4, ENTITY_ID.asVarInt(), steppedOrImmediate());
    }
}
