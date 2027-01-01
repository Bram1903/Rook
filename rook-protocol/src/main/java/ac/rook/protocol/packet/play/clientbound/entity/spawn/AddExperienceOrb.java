/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.spawn;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;

public final class AddExperienceOrb extends EntityPacket {
    private static final ObjectField<Vector3d> POSITION = new ObjectField<>(1);
    private static final IntField VALUE = new IntField(2);

    public AddExperienceOrb(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec entityId = ENTITY_ID.asVarInt();
        FieldCodec value = VALUE.asShort();
        codecs.from(Release.V1_21_4, entityId, POSITION.as(new Vector3dCodec()), value);
    }

    public void position(Vector3d position) {
        values.set(POSITION, position.immutable());
    }

    public double x() {
        return values.coordinateAt(POSITION, Axis.X);
    }

    public double y() {
        return values.coordinateAt(POSITION, Axis.Y);
    }

    public double z() {
        return values.coordinateAt(POSITION, Axis.Z);
    }
}
