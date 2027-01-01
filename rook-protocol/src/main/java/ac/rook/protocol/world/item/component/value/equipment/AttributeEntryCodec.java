/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.equipment;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;
import ac.rook.protocol.world.entity.equipment.EquipmentSlotGroup;
import ac.rook.protocol.world.item.component.value.equipment.ItemAttributeModifiers.Display;
import org.jspecify.annotations.Nullable;

final class AttributeEntryCodec implements Codec<ItemAttributeModifiers.Entry> {
    private final Codec<Attribute> attribute;
    private final Codec<AttributeModifier> modifier;
    private final Codec<EquipmentSlotGroup> slot;
    private final @Nullable Codec<Display> display;

    // from 1.21.6 how the tooltip shows the modifier follows
    AttributeEntryCodec(
            Codec<Attribute> attribute,
            Codec<AttributeModifier> modifier,
            Codec<EquipmentSlotGroup> slot,
            @Nullable Codec<Display> display) {
        this.attribute = attribute;
        this.modifier = modifier;
        this.slot = slot;
        this.display = display;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = attribute.skip(buffer, index, end);
        at = at < 0 ? -1 : modifier.skip(buffer, at, end);
        at = at < 0 ? -1 : slot.skip(buffer, at, end);
        return at < 0 || display == null ? at : display.skip(buffer, at, end);
    }

    @Override
    public ItemAttributeModifiers.Entry decode(Buffer buffer, int index) {
        int modifierAt = attribute.skip(buffer, index, buffer.length());
        int slotAt = modifier.skip(buffer, modifierAt, buffer.length());
        ItemAttributeModifiers.Entry entry = ItemAttributeModifiers.Entry.of(
                attribute.decode(buffer, index), modifier.decode(buffer, modifierAt), slot.decode(buffer, slotAt));
        int displayAt = slot.skip(buffer, slotAt, buffer.length());
        return display == null ? entry : entry.withDisplay(display.decode(buffer, displayAt));
    }

    @Override
    public int encode(Buffer buffer, int index, ItemAttributeModifiers.Entry value) {
        int at = attribute.encode(buffer, index, value.attribute());
        at = modifier.encode(buffer, at, value.modifier());
        at = slot.encode(buffer, at, value.slot());
        return display == null ? at : display.encode(buffer, at, value.display());
    }
}
