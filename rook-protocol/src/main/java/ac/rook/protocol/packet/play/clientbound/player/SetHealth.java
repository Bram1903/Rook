/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player;

import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class SetHealth extends ClientboundPacket {
    private static final FloatField HEALTH = new FloatField(0);
    private static final IntField FOOD = new IntField(1);
    private static final FloatField SATURATION = new FloatField(2);

    public SetHealth(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, HEALTH.asFloat(), FOOD.asVarInt(), SATURATION.asFloat());
    }

    public float saturation() {
        return values.floatAt(SATURATION);
    }

    public float health() {
        return values.floatAt(HEALTH);
    }

    public void health(float health) {
        values.set(HEALTH, health);
    }

    public int food() {
        return values.intAt(FOOD);
    }

    public void food(int food) {
        values.set(FOOD, food);
    }
}
