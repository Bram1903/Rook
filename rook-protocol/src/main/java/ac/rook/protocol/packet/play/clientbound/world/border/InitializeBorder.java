/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.border;

import ac.rook.protocol.codec.field.DoubleField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.LongField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class InitializeBorder extends ClientboundPacket {
    private static final DoubleField NEW_CENTER_X = new DoubleField(0);
    private static final DoubleField NEW_CENTER_Z = new DoubleField(1);
    private static final DoubleField OLD_SIZE = new DoubleField(2);
    private static final DoubleField NEW_SIZE = new DoubleField(3);
    private static final LongField LERP_TIME = new LongField(4);
    private static final IntField NEW_ABSOLUTE_MAX_SIZE = new IntField(5);
    private static final IntField WARNING_BLOCKS = new IntField(6);
    private static final IntField WARNING_TIME = new IntField(7);

    public InitializeBorder(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4,
                NEW_CENTER_X.asDouble(),
                NEW_CENTER_Z.asDouble(),
                OLD_SIZE.asDouble(),
                NEW_SIZE.asDouble(),
                LERP_TIME.asVarLong(),
                NEW_ABSOLUTE_MAX_SIZE.asVarInt(),
                WARNING_BLOCKS.asVarInt(),
                WARNING_TIME.asVarInt());
    }

    public double newCenterX() {
        return values.doubleAt(NEW_CENTER_X);
    }

    public double newCenterZ() {
        return values.doubleAt(NEW_CENTER_Z);
    }

    public double oldSize() {
        return values.doubleAt(OLD_SIZE);
    }

    public double newSize() {
        return values.doubleAt(NEW_SIZE);
    }

    public long lerpTime() {
        return values.longAt(LERP_TIME);
    }

    public int newAbsoluteMaxSize() {
        return values.intAt(NEW_ABSOLUTE_MAX_SIZE);
    }
}
