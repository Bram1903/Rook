/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.move;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.vector.LowPrecisionVectorCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;

public final class AddEntityMotion extends EntityPacket {
    private static final ObjectField<Vector3d> IMPULSE = new ObjectField<>(1);

    public AddEntityMotion(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V26_4, ENTITY_ID.asVarInt(), IMPULSE.as(new LowPrecisionVectorCodec()));
    }

    public Vector3d impulse() {
        return values.objectAt(IMPULSE);
    }

    public double impulseX() {
        return values.coordinateAt(IMPULSE, Axis.X);
    }

    public double impulseY() {
        return values.coordinateAt(IMPULSE, Axis.Y);
    }

    public double impulseZ() {
        return values.coordinateAt(IMPULSE, Axis.Z);
    }
}
