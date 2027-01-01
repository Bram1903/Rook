/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.inventory.screen;

import ac.rook.protocol.codec.field.BooleanField;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;

public final class ContainerSlotStateChanged extends ServerboundPacket {
    private static final IntField SLOT_ID = new IntField(0);
    private static final IntField CONTAINER_ID = new IntField(1);
    private static final BooleanField NEW_STATE = new BooleanField(2);

    public ContainerSlotStateChanged(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, SLOT_ID.asVarInt(), CONTAINER_ID.asVarInt(), NEW_STATE.asBoolean());
    }

    public int slotId() {
        return values.intAt(SLOT_ID);
    }

    public int containerId() {
        return values.intAt(CONTAINER_ID);
    }
}
