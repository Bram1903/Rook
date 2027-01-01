/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.border;

import ac.rook.protocol.codec.field.DoubleField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class SetBorderCenter extends ClientboundPacket {
    private static final DoubleField NEW_CENTER_X = new DoubleField(0);
    private static final DoubleField NEW_CENTER_Z = new DoubleField(1);

    public SetBorderCenter(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, NEW_CENTER_X.asDouble(), NEW_CENTER_Z.asDouble());
    }

    public double newCenterX() {
        return values.doubleAt(NEW_CENTER_X);
    }

    public double newCenterZ() {
        return values.doubleAt(NEW_CENTER_Z);
    }
}
