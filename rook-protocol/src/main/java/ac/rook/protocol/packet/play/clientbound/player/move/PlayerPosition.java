/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.move;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.rotation.RotationCodec;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.movement.Relative;
import ac.rook.protocol.world.entity.movement.codec.RelativeCodecs;
import org.jspecify.annotations.Nullable;

import java.util.Set;

public final class PlayerPosition extends ClientboundPacket {
    private static final IntField ID = new IntField(0);
    private static final ObjectField<Vector3d> POSITION = new ObjectField<>(1);
    private static final NullableField<Vector3d> MOTION = new NullableField<>(2);
    private static final ObjectField<Rotation> ROTATION = new ObjectField<>(3);
    private static final ObjectField<Set<Relative>> RELATIVES = new ObjectField<>(4);

    public PlayerPosition(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec position = POSITION.as(new Vector3dCodec());
        FieldCodec rotation = ROTATION.as(new RotationCodec());
        RelativeCodecs relatives = new RelativeCodecs();
        FieldCodec id = ID.asVarInt();
        codecs.from(
                Release.V1_21_4,
                id,
                position,
                MOTION.as(new Vector3dCodec()),
                rotation,
                RELATIVES.as(relatives.integer()));
    }

    public int id() {
        return values.intAt(ID);
    }

    public void id(int id) {
        values.set(ID, id);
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

    public void motion(@Nullable Vector3d motion) {
        values.set(MOTION, motion == null ? null : motion.immutable());
    }

    public double motionX() {
        return values.coordinateAt(MOTION, Axis.X);
    }

    public double motionY() {
        return values.coordinateAt(MOTION, Axis.Y);
    }

    public double motionZ() {
        return values.coordinateAt(MOTION, Axis.Z);
    }

    public Rotation rotation() {
        return values.objectAt(ROTATION);
    }

    public void rotation(Rotation rotation) {
        values.set(ROTATION, rotation);
    }

    public Set<Relative> relatives() {
        return values.objectAt(RELATIVES);
    }

    public void relatives(Set<Relative> relatives) {
        values.set(RELATIVES, Set.copyOf(relatives));
    }
}
