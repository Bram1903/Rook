/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.move;

import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.rotation.ByteAngleCodec;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;

public final class RotateHead extends EntityPacket {
    private static final FloatField HEAD_YAW = new FloatField(1);
    private static final ByteAngleCodec ANGLE = new ByteAngleCodec();

    public RotateHead(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ENTITY_ID.asVarInt(), HEAD_YAW.as(ANGLE));
    }

    public float headYaw() {
        return values.unchanged()
                ? Float.intBitsToFloat(
                        (int) ANGLE.decode(values.sentBuffer(), values.within(afterId(), ANGLE.fixedSize())))
                : values.floatAt(HEAD_YAW);
    }

    public void headYaw(float headYaw) {
        values.set(HEAD_YAW, headYaw);
    }
}
