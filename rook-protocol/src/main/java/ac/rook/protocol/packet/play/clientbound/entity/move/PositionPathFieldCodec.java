/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.move;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.geometry.vector.Vector3dCodec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.sent.CoordinateFieldCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.PositionStep;
import ac.rook.protocol.world.entity.movement.codec.PositionStepCodec;
import org.jspecify.annotations.Nullable;

import java.util.List;

// a type of path vanilla does not know is one step, and a path of steps without one is unreadable, as vanilla reads it
public final class PositionPathFieldCodec implements CoordinateFieldCodec {
    private static final NumberCodec TYPE = new VarIntCodec();
    private static final int STEPPED = 1;
    private static final Vector3dCodec POSITION = new Vector3dCodec();
    private static final PositionStepCodec STEP = new PositionStepCodec();
    private static final Codec<List<PositionStep>> STEPS = new ListCodec<>(STEP);
    private static final NumberCodec STEP_COUNT = new VarIntCodec();
    private static final NumberCodec FLAG = new BooleanCodec();

    private final ObjectField<Vector3d> position;
    private final NullableField<List<PositionStep>> steps;
    private final @Nullable BooleanField startImmediately;

    public PositionPathFieldCodec(ObjectField<Vector3d> position, NullableField<List<PositionStep>> steps) {
        this(position, steps, null);
    }

    public PositionPathFieldCodec(
            ObjectField<Vector3d> position,
            NullableField<List<PositionStep>> steps,
            @Nullable BooleanField startImmediately) {
        this.position = position;
        this.steps = steps;
        this.startImmediately = startImmediately;
    }

    @Override
    public long fields() {
        return position.bit() | steps.bit() | (startImmediately == null ? 0 : startImmediately.bit());
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = TYPE.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        if (linear(buffer, index)) {
            return POSITION.skip(buffer, at, end);
        }
        int next = STEPS.skip(buffer, at, end);
        if (next < 0 || TYPE.decode(buffer, at) == 0) {
            return -1;
        }
        return startImmediately == null ? next : FLAG.skip(buffer, next, end);
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        int at = TYPE.skip(buffer, index, end);
        if (linear(buffer, index)) {
            values.storeObject(position.index(), POSITION.decode(buffer, at));
            values.storeObject(steps.index(), List.of());
            if (startImmediately != null) {
                values.storeNumber(startImmediately.index(), 0);
            }
            return;
        }
        List<PositionStep> sent = STEPS.decode(buffer, at);
        values.storeObject(position.index(), sent.getLast().position());
        values.storeObject(steps.index(), sent);
        if (startImmediately != null) {
            int flag = STEPS.skip(buffer, at, end);
            values.storeNumber(startImmediately.index(), FLAG.decode(buffer, flag) != 0 ? 1 : 0);
        }
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        List<PositionStep> sent = values.nullableAt(steps);
        if (sent == null || sent.isEmpty()) {
            return POSITION.encode(buffer, TYPE.encode(buffer, index, 0), values.objectAt(position));
        }
        int at = STEPS.encode(buffer, TYPE.encode(buffer, index, STEPPED), sent);
        return startImmediately == null ? at : FLAG.encode(buffer, at, values.booleanAt(startImmediately) ? 1 : 0);
    }

    @Override
    public boolean readsCoordinates(int field) {
        return field == position.index();
    }

    @Override
    public boolean present(int field, Buffer buffer, int index) {
        return true;
    }

    @Override
    public double coordinate(int field, Buffer buffer, int index, Axis axis) {
        int at = TYPE.skip(buffer, index, buffer.length());
        if (linear(buffer, index)) {
            return POSITION.coordinate(buffer, at, axis);
        }
        long count = STEP_COUNT.decode(buffer, at);
        int last = STEP_COUNT.skip(buffer, at, buffer.length());
        for (long skipped = 1; skipped < count; skipped++) {
            last = STEP.skip(buffer, last, buffer.length());
        }
        return POSITION.coordinate(buffer, last, axis);
    }

    private static boolean linear(Buffer buffer, int index) {
        return TYPE.decode(buffer, index) != STEPPED;
    }
}
