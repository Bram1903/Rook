/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.move;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.rotation.RotationCodec;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.movement.Relative;
import ac.rook.protocol.world.entity.movement.codec.RelativeCodecs;
import org.jspecify.annotations.Nullable;

import java.util.Set;

public final class TeleportEntity extends EntityPacket {
    private static final ObjectField<Vector3d> POSITION = new ObjectField<>(1);
    private static final NullableField<Vector3d> MOTION = new NullableField<>(2);
    private static final ObjectField<Rotation> ROTATION = new ObjectField<>(3);
    private static final NullableField<Set<Relative>> RELATIVES = new NullableField<>(4);
    private static final BooleanField ON_GROUND = new BooleanField(5);

    public TeleportEntity(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec entityId = ENTITY_ID.asVarInt();
        FieldCodec onGround = ON_GROUND.asBoolean();
        codecs.from(
                Release.V1_21_4,
                entityId,
                POSITION.as(new Vector3dCodec()),
                MOTION.as(new Vector3dCodec()),
                ROTATION.as(new RotationCodec()),
                RELATIVES.as(new RelativeCodecs().integer()),
                onGround);
    }

    public Vector3d position() {
        return values.objectAt(POSITION);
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

    public @Nullable Vector3d motion() {
        return values.nullableAt(MOTION);
    }

    public void motion(@Nullable Vector3d motion) {
        values.set(MOTION, motion == null ? null : motion.immutable());
    }

    public Rotation rotation() {
        return values.objectAt(ROTATION);
    }

    public void rotation(Rotation rotation) {
        values.set(ROTATION, rotation);
    }

    public Set<Relative> relatives() {
        Set<Relative> relatives = values.nullableAt(RELATIVES);
        return relatives == null ? Set.of() : relatives;
    }

    public void relatives(Set<Relative> relatives) {
        values.set(RELATIVES, Set.copyOf(relatives));
    }

    public boolean onGround() {
        return values.booleanAt(ON_GROUND);
    }

    public void onGround(boolean onGround) {
        values.set(ON_GROUND, onGround);
    }
}
