/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.vehicle;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.rotation.RotationCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class ServerboundMoveVehicle extends ServerboundPacket {
    private static final LeadingPosition POSITION = new LeadingPosition(new ObjectField<>(0));
    private static final ObjectField<Rotation> ROTATION = new ObjectField<>(1);
    private static final BooleanField ON_GROUND = new BooleanField(2);

    public ServerboundMoveVehicle(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec position = POSITION.codec();
        FieldCodec rotation = ROTATION.as(new RotationCodec());
        codecs.from(Release.V1_21_4, position, rotation, ON_GROUND.asBoolean());
    }

    @Override
    public boolean finite() {
        return POSITION.finite(values) && rotation().finite();
    }

    public void position(Vector3d position) {
        POSITION.set(values, position);
    }

    public double x() {
        return POSITION.coordinate(values, Axis.X);
    }

    public double y() {
        return POSITION.coordinate(values, Axis.Y);
    }

    public double z() {
        return POSITION.coordinate(values, Axis.Z);
    }

    public Rotation rotation() {
        return values.objectAt(ROTATION);
    }

    public void rotation(Rotation rotation) {
        values.set(ROTATION, rotation);
    }

    public boolean onGround() {
        return values.booleanAt(ON_GROUND);
    }

    public void onGround(boolean onGround) {
        values.set(ON_GROUND, onGround);
    }
}
