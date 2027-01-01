/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.move;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.FloatField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class PlayerRotation extends ClientboundPacket {
    private static final FloatField YAW = new FloatField(0);
    private static final BooleanField RELATIVE_YAW = new BooleanField(1);
    private static final FloatField PITCH = new FloatField(2);
    private static final BooleanField RELATIVE_PITCH = new BooleanField(3);

    public PlayerRotation(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec yaw = YAW.asFloat();
        FieldCodec pitch = PITCH.asFloat();
        codecs.from(Release.V1_21_4, yaw, pitch);
        codecs.from(Release.V1_21_9, yaw, RELATIVE_YAW.asBoolean(), pitch, RELATIVE_PITCH.asBoolean());
    }

    public Rotation rotation() {
        return new Rotation(values.floatAt(YAW), values.floatAt(PITCH));
    }

    public void rotation(Rotation rotation) {
        values.set(YAW, rotation.yaw());
        values.set(PITCH, rotation.pitch());
    }

    public boolean relativeYaw() {
        return values.booleanAt(RELATIVE_YAW);
    }

    public boolean relativePitch() {
        return values.booleanAt(RELATIVE_PITCH);
    }
}
