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
import ac.rook.protocol.codec.geometry.vector.DeltaCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.world.entity.movement.DeltaStep;

import java.util.List;

public abstract sealed class MoveEntityDelta extends EntityPacket
        permits MoveEntityPosition, MoveEntityPositionRotation {
    static final BooleanField ON_GROUND = new BooleanField(1);
    static final ObjectField<Vector3d> DELTA = new ObjectField<>(2);
    static final NullableField<List<DeltaStep>> STEPS = new NullableField<>(3);
    static final BooleanField START_IMMEDIATELY = new BooleanField(4);
    static final DeltaCodec IN_ONE = new DeltaCodec();
    private static final int ON_GROUND_BIT = 1;
    private static final int NOT_IN_ONE = -1;

    private final boolean stepped;

    MoveEntityDelta(FieldValues values) {
        super(values);
        this.stepped = values.layout().has(STEPS);
    }

    public final Vector3d delta() {
        return values.objectAt(DELTA);
    }

    public final void delta(Vector3d delta) {
        values.set(DELTA, delta.immutable());
        values.set(STEPS, List.of());
    }

    public final double deltaX() {
        return delta(Axis.X);
    }

    public final double deltaY() {
        return delta(Axis.Y);
    }

    public final double deltaZ() {
        return delta(Axis.Z);
    }

    private double delta(Axis axis) {
        int inOne = inOne();
        return inOne >= 0
                ? IN_ONE.coordinate(values.sentBuffer(), values.within(inOne, IN_ONE.fixedSize()), axis)
                : values.coordinateAt(DELTA, axis);
    }

    public final List<DeltaStep> steps() {
        if (inOne() >= 0) {
            return List.of();
        }
        List<DeltaStep> steps = values.nullableAt(STEPS);
        return steps != null ? steps : List.of();
    }

    // where a move in one starts, from 26.3 behind a varint with the ground in its lowest bit and a count of steps
    // above
    private int inOne() {
        if (!values.unchanged()) {
            return NOT_IN_ONE;
        }
        int index = values.within(afterId(), 1);
        if (!stepped) {
            return index;
        }
        int properties = values.sentBuffer().byteAt(index);
        return properties == 0 || properties == ON_GROUND_BIT ? index + 1 : NOT_IN_ONE;
    }

    public final boolean startImmediately() {
        return values.booleanAt(START_IMMEDIATELY);
    }

    public final boolean onGround() {
        return values.booleanAt(ON_GROUND);
    }

    public final void onGround(boolean onGround) {
        values.set(ON_GROUND, onGround);
    }

    static FieldCodec stepped() {
        return new SteppedDeltaFieldCodec(ON_GROUND, DELTA, STEPS, IN_ONE);
    }

    static FieldCodec steppedOrImmediate() {
        return new SteppedDeltaFieldCodec(ON_GROUND, DELTA, STEPS, START_IMMEDIATELY, IN_ONE);
    }
}
