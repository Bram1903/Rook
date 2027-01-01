/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.inventory.screen;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class ClientboundContainerClose extends ClientboundPacket {
    private static final IntField CONTAINER_ID = new IntField(0);

    public ClientboundContainerClose(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, CONTAINER_ID.asVarInt());
    }

    public int containerId() {
        return values.intAt(CONTAINER_ID);
    }

    public void containerId(int containerId) {
        values.set(CONTAINER_ID, containerId);
    }
}
