/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.move;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.sent.CoordinateCodec;
import ac.rook.protocol.codec.sent.CoordinateFieldCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.DeltaStep;
import ac.rook.protocol.world.entity.movement.codec.DeltaStepCodec;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SteppedDeltaFieldCodec implements CoordinateFieldCodec {
    private static final NumberCodec PROPERTIES = new VarIntCodec();
    private static final int ON_GROUND = 1;
    private static final int MIN_STEP_BYTES = 7;
    private static final NumberCodec FLAG = new BooleanCodec();

    private final BooleanField onGround;
    private final ObjectField<Vector3d> delta;
    private final NullableField<List<DeltaStep>> steps;
    private final @Nullable BooleanField startImmediately;
    private final CoordinateCodec<Vector3d> linear;
    private final DeltaStepCodec step;

    public SteppedDeltaFieldCodec(
            BooleanField onGround,
            ObjectField<Vector3d> delta,
            NullableField<List<DeltaStep>> steps,
            CoordinateCodec<Vector3d> linear) {
        this(onGround, delta, steps, null, linear);
    }

    public SteppedDeltaFieldCodec(
            BooleanField onGround,
            ObjectField<Vector3d> delta,
            NullableField<List<DeltaStep>> steps,
            @Nullable BooleanField startImmediately,
            CoordinateCodec<Vector3d> linear) {
        this.onGround = onGround;
        this.delta = delta;
        this.steps = steps;
        this.startImmediately = startImmediately;
        this.linear = linear;
        this.step = new DeltaStepCodec(linear);
    }

    @Override
    public long fields() {
        return onGround.bit() | delta.bit() | steps.bit() | (startImmediately == null ? 0 : startImmediately.bit());
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = PROPERTIES.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        int count = stepCount(buffer, index);
        if (count == 0) {
            return linear.skip(buffer, at, end);
        }
        if (startImmediately != null) {
            at = FLAG.skip(buffer, at, end);
            if (at < 0) {
                return -1;
            }
        }
        if (count > (end - at) / MIN_STEP_BYTES) {
            return -1;
        }
        for (int read = 0; read < count && at >= 0; read++) {
            at = step.skip(buffer, at, end);
        }
        return at;
    }

    @Override
    public void decode(Buffer buffer, int index, int end, StoredValues values) {
        int count = stepCount(buffer, index);
        values.storeNumber(onGround.index(), PROPERTIES.decode(buffer, index) & ON_GROUND);
        int at = PROPERTIES.skip(buffer, index, end);
        if (count == 0) {
            values.storeObject(delta.index(), linear.decode(buffer, at));
            values.storeObject(steps.index(), List.of());
            if (startImmediately != null) {
                values.storeNumber(startImmediately.index(), 0);
            }
            return;
        }
        if (startImmediately != null) {
            values.storeNumber(startImmediately.index(), FLAG.decode(buffer, at) != 0 ? 1 : 0);
            at = FLAG.skip(buffer, at, end);
        }
        List<DeltaStep> sent = new ArrayList<>(count);
        for (int read = 0; read < count; read++) {
            sent.add(step.decode(buffer, at));
            at = step.skip(buffer, at, end);
        }
        values.storeObject(delta.index(), sum(sent));
        values.storeObject(steps.index(), Collections.unmodifiableList(sent));
    }

    @Override
    public int encode(Buffer buffer, int index, FieldValues values) {
        List<DeltaStep> sent = values.nullableAt(steps);
        int count = sent == null ? 0 : sent.size();
        int at = PROPERTIES.encode(buffer, index, (values.booleanAt(onGround) ? ON_GROUND : 0) | (long) count << 1);
        if (sent == null || sent.isEmpty()) {
            return linear.encode(buffer, at, values.objectAt(delta));
        }
        if (startImmediately != null) {
            at = FLAG.encode(buffer, at, values.booleanAt(startImmediately) ? 1 : 0);
        }
        for (DeltaStep next : sent) {
            at = step.encode(buffer, at, next);
        }
        return at;
    }

    @Override
    public boolean readsCoordinates(int field) {
        return field == delta.index();
    }

    @Override
    public boolean present(int field, Buffer buffer, int index) {
        return true;
    }

    @Override
    public double coordinate(int field, Buffer buffer, int index, Axis axis) {
        int count = stepCount(buffer, index);
        int at = PROPERTIES.skip(buffer, index, buffer.length());
        if (count == 0) {
            return linear.coordinate(buffer, at, axis);
        }
        if (startImmediately != null) {
            at = FLAG.skip(buffer, at, buffer.length());
        }
        double total = 0.0;
        for (int read = 0; read < count; read++) {
            total += linear.coordinate(buffer, step.deltaStart(buffer, at), axis);
            at = step.skip(buffer, at, buffer.length());
        }
        return total;
    }

    public static Vector3d sum(List<DeltaStep> steps) {
        Vector3d total = Vector3d.of(0, 0, 0);
        for (DeltaStep next : steps) {
            total = total.add(next.delta());
        }
        return total;
    }

    private static int stepCount(Buffer buffer, int index) {
        return (int) PROPERTIES.decode(buffer, index) >>> 1;
    }
}
