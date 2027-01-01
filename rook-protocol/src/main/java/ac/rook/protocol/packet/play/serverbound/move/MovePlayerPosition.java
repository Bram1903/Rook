/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.move;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.serverbound.vehicle.LeadingPosition;
import ac.rook.protocol.release.Release;

public final class MovePlayerPosition extends MovePlayer {
    private static final LeadingPosition POSITION = new LeadingPosition(new ObjectField<>(2));

    public MovePlayerPosition(FieldValues values) {
        super(values, LeadingPosition.SIZE);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, POSITION.codec(), flags());
    }

    @Override
    public boolean finite() {
        return POSITION.finite(values);
    }

    public Vector3d position() {
        return Vector3d.of(x(), y(), z());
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
}
