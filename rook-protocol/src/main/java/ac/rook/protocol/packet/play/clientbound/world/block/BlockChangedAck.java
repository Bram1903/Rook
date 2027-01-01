/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.block;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class BlockChangedAck extends ClientboundPacket {
    private static final IntField SEQUENCE = new IntField(0);

    public BlockChangedAck(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, SEQUENCE.asVarInt());
    }

    public int sequence() {
        return values.intAt(SEQUENCE);
    }

    public void sequence(int sequence) {
        values.set(SEQUENCE, sequence);
    }
}
