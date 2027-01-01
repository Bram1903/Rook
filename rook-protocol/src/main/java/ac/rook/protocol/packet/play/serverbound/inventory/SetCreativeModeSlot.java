/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.inventory;

import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.codec.ItemStackCodecs;

public final class SetCreativeModeSlot extends ServerboundPacket {
    private static final IntField SLOT = new IntField(0);
    private static final ObjectField<ItemStack> ITEM = new ObjectField<>(1);

    public SetCreativeModeSlot(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, SLOT.asShort(), ITEM.as(new ItemStackCodecs().creativeSlot()));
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
