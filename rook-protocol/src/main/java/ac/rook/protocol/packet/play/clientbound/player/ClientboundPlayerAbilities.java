/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.codec.flag.FlagsFieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class ClientboundPlayerAbilities extends ClientboundPacket {
    private static final BooleanField INVULNERABLE = new BooleanField(0);
    private static final BooleanField FLYING = new BooleanField(1);
    private static final BooleanField CAN_FLY = new BooleanField(2);
    private static final BooleanField INSTABUILD = new BooleanField(3);
    private static final FloatField FLYING_SPEED = new FloatField(4);
    private static final FloatField WALKING_SPEED = new FloatField(5);

    public ClientboundPlayerAbilities(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(
                Release.V1_21_4,
                new FlagsFieldCodec(INVULNERABLE, FLYING, CAN_FLY, INSTABUILD),
                FLYING_SPEED.asFloat(),
                WALKING_SPEED.asFloat());
    }

    public void invulnerable(boolean invulnerable) {
        values.set(INVULNERABLE, invulnerable);
    }

    public boolean flying() {
        return values.booleanAt(FLYING);
    }

    public void flying(boolean flying) {
        values.set(FLYING, flying);
    }

    public boolean canFly() {
        return values.booleanAt(CAN_FLY);
    }

    public void canFly(boolean canFly) {
        values.set(CAN_FLY, canFly);
    }

    public boolean instabuild() {
        return values.booleanAt(INSTABUILD);
    }

    public void instabuild(boolean instabuild) {
        values.set(INSTABUILD, instabuild);
    }

    public float flyingSpeed() {
        return values.floatAt(FLYING_SPEED);
    }

    public void flyingSpeed(float flyingSpeed) {
        values.set(FLYING_SPEED, flyingSpeed);
    }

    public float walkingSpeed() {
        return values.floatAt(WALKING_SPEED);
    }

    public void walkingSpeed(float walkingSpeed) {
        values.set(WALKING_SPEED, walkingSpeed);
    }
}
