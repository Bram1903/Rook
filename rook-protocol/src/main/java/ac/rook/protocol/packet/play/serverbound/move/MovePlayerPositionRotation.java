/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.move;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.rotation.RotationCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.serverbound.vehicle.LeadingPosition;
import ac.rook.protocol.release.Release;

public final class MovePlayerPositionRotation extends MovePlayer {
    private static final LeadingPosition POSITION = new LeadingPosition(new ObjectField<>(2));
    private static final ObjectField<Rotation> ROTATION = new ObjectField<>(3);
    private static final RotationCodec ROTATIONS = new RotationCodec();

    public MovePlayerPositionRotation(FieldValues values) {
        super(values, LeadingPosition.SIZE + ROTATIONS.fixedSize());
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, POSITION.codec(), ROTATION.as(ROTATIONS), flags());
    }

    @Override
    public boolean finite() {
        return POSITION.finite(values) && rotation().finite();
    }

    public Vector3d position() {
        return values.objectAt(POSITION.field());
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
}
