/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.common.clientbound.connection;

import ac.rook.protocol.codec.field.LongField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class ClientboundKeepAlive extends ClientboundPacket {
    private static final LongField ID = new LongField(0);

    public ClientboundKeepAlive(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ID.asLong());
    }

    public long id() {
        return values.longAt(ID);
    }

    public void id(long id) {
        values.set(ID, id);
    }
}
