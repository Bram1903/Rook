/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.inventory;

import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.collection.ListCodec;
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

import java.util.List;

public final class ContainerSetContent extends ClientboundPacket {
    private static final IntField CONTAINER_ID = new IntField(0);
    private static final IntField STATE_ID = new IntField(1);
    private static final ObjectField<List<ItemStack>> ITEMS = new ObjectField<>(2);
    private static final ObjectField<ItemStack> CARRIED_ITEM = new ObjectField<>(3);

    public ContainerSetContent(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        CodecByProtocol<ItemStack> stacks = new ItemStackCodecs().optional();
        FieldCodec stateId = STATE_ID.asVarInt();
        FieldCodecByProtocol items = ITEMS.as(protocol -> new ListCodec<>(stacks.on(protocol)));
        FieldCodecByProtocol carriedItem = CARRIED_ITEM.as(stacks);
        codecs.from(Release.V1_21_4, CONTAINER_ID.asVarInt(), stateId, items, carriedItem);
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

    public List<ItemStack> items() {
        return values.objectAt(ITEMS);
    }

    public void items(List<ItemStack> items) {
        values.set(ITEMS, List.copyOf(items));
    }

    public int itemCount() {
        return items().size();
    }

    public ItemStack carriedItem() {
        return values.objectAt(CARRIED_ITEM);
    }

    public void carriedItem(ItemStack carriedItem) {
        values.set(CARRIED_ITEM, carriedItem);
    }
}
