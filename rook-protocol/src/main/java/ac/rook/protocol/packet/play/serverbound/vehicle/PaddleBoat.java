/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.vehicle;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class PaddleBoat extends ServerboundPacket {
    private static final BooleanField LEFT = new BooleanField(0);
    private static final BooleanField RIGHT = new BooleanField(1);

    public PaddleBoat(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, LEFT.asBoolean(), RIGHT.asBoolean());
    }

    public boolean left() {
        return values.booleanAt(LEFT);
    }

    public boolean right() {
        return values.booleanAt(RIGHT);
    }
}
