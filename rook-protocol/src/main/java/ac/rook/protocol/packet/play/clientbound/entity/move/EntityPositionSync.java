/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.move;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.FloatField;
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
import ac.rook.protocol.world.entity.movement.PositionStep;

import java.util.List;

public final class EntityPositionSync extends EntityPacket {
    private static final ObjectField<Vector3d> POSITION = new ObjectField<>(1);
    private static final NullableField<List<PositionStep>> STEPS = new NullableField<>(2);
    private static final NullableField<Vector3d> MOTION = new NullableField<>(3);
    private static final ObjectField<Rotation> ROTATION = new ObjectField<>(4);
    private static final BooleanField ON_GROUND = new BooleanField(5);
    private static final FloatField HEAD_YAW = new FloatField(6);
    private static final BooleanField START_IMMEDIATELY = new BooleanField(7);
    private static final Vector3dCodec VECTOR = new Vector3dCodec();
    private static final int LINEAR = 0;
    private static final int NOT_IN_ONE = -1;

    private final boolean stepped;

    public EntityPositionSync(FieldValues values) {
        super(values);
        this.stepped = values.layout().has(STEPS);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec entityId = ENTITY_ID.asVarInt();
        FieldCodec rotation = ROTATION.as(new RotationCodec());
        FieldCodec onGround = ON_GROUND.asBoolean();
        codecs.from(Release.V1_21_4, entityId, POSITION.as(VECTOR), MOTION.as(VECTOR), rotation, onGround);
        codecs.from(Release.V26_3, entityId, new PositionPathFieldCodec(POSITION, STEPS), rotation, onGround);
        codecs.from(
                Release.V26_4,
                entityId,
                new PositionPathFieldCodec(POSITION, STEPS, START_IMMEDIATELY),
                rotation,
                HEAD_YAW.asFloat(),
                onGround);
    }

    public Vector3d position() {
        return values.objectAt(POSITION);
    }

    public void position(Vector3d position) {
        values.set(POSITION, position.immutable());
        values.set(STEPS, List.of());
    }

    public double x() {
        return position(Axis.X);
    }

    public double y() {
        return position(Axis.Y);
    }

    public double z() {
        return position(Axis.Z);
    }

    private double position(Axis axis) {
        int inOne = inOne();
        return inOne >= 0
                ? VECTOR.coordinate(values.sentBuffer(), values.within(inOne, VECTOR.fixedSize()), axis)
                : values.coordinateAt(POSITION, axis);
    }

    // where a position with no steps to it starts, from 26.3 behind the type of its path
    private int inOne() {
        if (!values.unchanged()) {
            return NOT_IN_ONE;
        }
        int index = values.within(afterId(), 1);
        if (!stepped) {
            return index;
        }
        return values.sentBuffer().byteAt(index) == LINEAR ? index + 1 : NOT_IN_ONE;
    }

    public List<PositionStep> steps() {
        if (inOne() >= 0) {
            return List.of();
        }
        List<PositionStep> steps = values.nullableAt(STEPS);
        return steps != null ? steps : List.of();
    }

    public void steps(List<PositionStep> steps) {
        List<PositionStep> copy = List.copyOf(steps);
        if (!values.has(STEPS)) {
            return;
        }
        values.set(STEPS, copy);
        if (!copy.isEmpty()) {
            values.set(POSITION, copy.getLast().position());
        }
    }

    public void motion(Vector3d motion) {
        values.set(MOTION, motion.immutable());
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

    public boolean startImmediately() {
        return values.booleanAt(START_IMMEDIATELY);
    }

    public void startImmediately(boolean startImmediately) {
        values.set(START_IMMEDIATELY, startImmediately);
    }

    public void headYaw(float headYaw) {
        values.set(HEAD_YAW, headYaw);
    }
}
