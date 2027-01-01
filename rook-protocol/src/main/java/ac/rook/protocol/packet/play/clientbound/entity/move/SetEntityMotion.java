/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.move;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.object.ObjectFieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.geometry.vector.LowPrecisionVectorCodec;
import ac.rook.protocol.codec.geometry.vector.ShortMotionCodec;
import ac.rook.protocol.geometry.direction.Axis;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;

public final class SetEntityMotion extends EntityPacket {
    private static final ObjectField<Vector3d> MOTION = new ObjectField<>(1);
    private static final ShortMotionCodec SHORTS = new ShortMotionCodec();
    private static final LowPrecisionVectorCodec LOW_PRECISION = new LowPrecisionVectorCodec();

    private final boolean shorts;

    public SetEntityMotion(FieldValues values) {
        super(values);
        this.shorts = values.layout().of(MOTION) instanceof ObjectFieldCodec<?> motion && motion.codec() == SHORTS;
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ENTITY_ID.asVarInt(), MOTION.as(SHORTS));
        codecs.from(Release.V1_21_9, ENTITY_ID.asVarInt(), MOTION.as(LOW_PRECISION));
    }

    public Vector3d motion() {
        return values.objectAt(MOTION);
    }

    public void motion(Vector3d motion) {
        values.set(MOTION, motion.immutable());
    }

    public double motionX() {
        return motion(Axis.X);
    }

    public double motionY() {
        return motion(Axis.Y);
    }

    public double motionZ() {
        return motion(Axis.Z);
    }

    private double motion(Axis axis) {
        if (!values.unchanged()) {
            return values.coordinateAt(MOTION, axis);
        }
        Buffer buffer = values.sentBuffer();
        if (shorts) {
            return SHORTS.coordinate(buffer, values.within(afterId(), SHORTS.fixedSize()), axis);
        }
        int index = values.within(afterId(), 1);
        values.within(LOW_PRECISION.skip(buffer, index, values.end()), 0);
        return LOW_PRECISION.coordinate(buffer, index, axis);
    }
}
