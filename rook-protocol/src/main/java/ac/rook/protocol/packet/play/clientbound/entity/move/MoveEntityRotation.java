/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.move;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.rotation.ByteRotationCodec;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;

public final class MoveEntityRotation extends EntityPacket {
    private static final ObjectField<Rotation> ROTATION = new ObjectField<>(1);
    private static final BooleanField ON_GROUND = new BooleanField(2);

    public MoveEntityRotation(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec entityId = ENTITY_ID.asVarInt();
        FieldCodec rotation = ROTATION.as(new ByteRotationCodec());
        codecs.from(Release.V1_21_4, entityId, rotation, ON_GROUND.asBoolean());
        codecs.from(Release.V26_3, entityId, ON_GROUND.asBoolean(), rotation);
    }

    public Rotation rotation() {
        return values.objectAt(ROTATION);
    }

    public boolean onGround() {
        return values.booleanAt(ON_GROUND);
    }
}
