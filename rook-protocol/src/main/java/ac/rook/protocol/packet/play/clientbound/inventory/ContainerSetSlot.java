/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.inventory;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.codec.ItemStackCodecs;

public final class ContainerSetSlot extends ClientboundPacket {
    private static final IntField CONTAINER_ID = new IntField(0);
    private static final IntField STATE_ID = new IntField(1);
    private static final IntField SLOT = new IntField(2);
    private static final ObjectField<ItemStack> ITEM = new ObjectField<>(3);

    public ContainerSetSlot(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        FieldCodec slot = SLOT.asShort();
        FieldCodec stateId = STATE_ID.asVarInt();
        FieldCodecByProtocol item = ITEM.as(new ItemStackCodecs().optional());
        codecs.from(Release.V1_21_4, CONTAINER_ID.asVarInt(), stateId, slot, item);
    }

    public int containerId() {
        return values.intAt(CONTAINER_ID);
    }

    public void containerId(int containerId) {
        values.set(CONTAINER_ID, containerId);
    }

    public int stateId() {
        return values.intAt(STATE_ID);
    }

    public void stateId(int stateId) {
        values.set(STATE_ID, stateId);
    }

    public int slot() {
        return values.intAt(SLOT);
    }

    public void slot(int slot) {
        values.set(SLOT, slot);
    }

    public ItemStack item() {
        return values.objectAt(ITEM);
    }

    public void item(ItemStack item) {
        values.set(ITEM, item);
    }
}
