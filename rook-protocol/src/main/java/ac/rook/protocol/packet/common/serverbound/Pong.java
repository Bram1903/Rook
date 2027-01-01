/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.serverbound;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class Pong extends ServerboundPacket {
    private static final IntField ID = new IntField(0);

    public Pong(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ID.asInt());
    }

    public int id() {
        return values.unchanged()
                ? values.sentBuffer().intAt(values.within(values.start(), Integer.BYTES))
                : values.intAt(ID);
    }

    public void id(int id) {
        values.set(ID, id);
    }
}
