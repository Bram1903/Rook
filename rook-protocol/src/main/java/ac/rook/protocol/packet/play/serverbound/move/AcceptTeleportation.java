/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.move;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.rotation.RotationCodec;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

public final class AcceptTeleportation extends ServerboundPacket {
    private static final IntField ID = new IntField(0);
    private static final NullableField<Vector3d> POSITION = new NullableField<>(1);
    private static final NullableField<Rotation> ROTATION = new NullableField<>(2);

    public AcceptTeleportation(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ID.asVarInt());
        codecs.from(Release.V26_3, ID.asVarInt(), POSITION.as(new Vector3dCodec()), ROTATION.as(new RotationCodec()));
    }

    @Override
    public boolean finite() {
        Vector3d position = position();
        Rotation rotation = rotation();
        return (position == null || position.finite()) && (rotation == null || rotation.finite());
    }

    public int id() {
        return values.intAt(ID);
    }

    public void id(int id) {
        values.set(ID, id);
    }

    public @Nullable Vector3d position() {
        return values.nullableAt(POSITION);
    }

    public void position(Vector3d position) {
        values.set(POSITION, position.immutable());
    }

    public @Nullable Rotation rotation() {
        return values.nullableAt(ROTATION);
    }

    public void rotation(Rotation rotation) {
        values.set(ROTATION, rotation);
    }
}
