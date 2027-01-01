/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.state;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class TickingState extends ClientboundPacket {
    private static final FloatField TICK_RATE = new FloatField(0);
    private static final BooleanField FROZEN = new BooleanField(1);

    public TickingState(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, TICK_RATE.asFloat(), FROZEN.asBoolean());
    }

    public float tickRate() {
        return values.floatAt(TICK_RATE);
    }

    public void tickRate(float tickRate) {
        values.set(TICK_RATE, tickRate);
    }

    public boolean frozen() {
        return values.booleanAt(FROZEN);
    }

    public void frozen(boolean frozen) {
        values.set(FROZEN, frozen);
    }
}
