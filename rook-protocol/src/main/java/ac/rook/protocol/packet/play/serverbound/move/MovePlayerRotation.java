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
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class MovePlayerRotation extends MovePlayer {
    private static final ObjectField<Rotation> ROTATION = new ObjectField<>(3);
    private static final RotationCodec ROTATIONS = new RotationCodec();

    public MovePlayerRotation(FieldValues values) {
        super(values, ROTATIONS.fixedSize());
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ROTATION.as(ROTATIONS), flags());
    }

    @Override
    public boolean finite() {
        return rotation().finite();
    }

    public Rotation rotation() {
        return values.objectAt(ROTATION);
    }

    public void rotation(Rotation rotation) {
        values.set(ROTATION, rotation);
    }
}
