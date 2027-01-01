/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.vehicle;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;

public record LeadingPosition(ObjectField<Vector3d> field) {

    private static final Vector3dCodec CODEC = new Vector3dCodec();
    public static final int SIZE = CODEC.fixedSize();

    public FieldCodec codec() {
        return field.as(CODEC);
    }

    public void set(FieldValues values, Vector3d position) {
        values.set(field, position.immutable());
    }

    public boolean finite(FieldValues values) {
        return Vector3d.finite(coordinate(values, Axis.X), coordinate(values, Axis.Y), coordinate(values, Axis.Z));
    }

    public double coordinate(FieldValues values, Axis axis) {
        return values.unchanged()
                ? CODEC.coordinate(values.sentBuffer(), values.within(values.start(), SIZE), axis)
                : values.coordinateAt(field, axis);
    }
}
