/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.equipment;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.world.item.ItemStack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// each slot is a byte whose high bit says another follows, and an id vanilla lacks is unreadable
public final class EquipmentCodec implements Codec<Map<EquipmentSlot, ItemStack>> {
    private static final NumberCodec SLOT = new ByteCodec();
    private static final int ANOTHER_FOLLOWS = 0x80;
    private static final int ID = 0x7f;

    private final List<EquipmentSlot> slots;
    private final Codec<ItemStack> stack;

    public EquipmentCodec(List<EquipmentSlot> slots, Codec<ItemStack> stack) {
        this.slots = List.copyOf(slots);
        this.stack = stack;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = index;
        long sent;
        do {
            int next = SLOT.skip(buffer, at, end);
            if (next < 0) {
                return -1;
            }
            sent = SLOT.decode(buffer, at);
            if ((sent & ID) >= slots.size()) {
                return -1;
            }
            at = stack.skip(buffer, next, end);
        } while (at >= 0 && (sent & ANOTHER_FOLLOWS) != 0);
        return at;
    }

    @Override
    public Map<EquipmentSlot, ItemStack> decode(Buffer buffer, int index) {
        Map<EquipmentSlot, ItemStack> equipment = new LinkedHashMap<>();
        int at = index;
        long sent;
        do {
            sent = SLOT.decode(buffer, at);
            at = SLOT.skip(buffer, at, buffer.length());
            equipment.put(slots.get((int) (sent & ID)), stack.decode(buffer, at));
            at = stack.skip(buffer, at, buffer.length());
        } while ((sent & ANOTHER_FOLLOWS) != 0);
        return Collections.unmodifiableMap(equipment);
    }

    @Override
    public int encode(Buffer buffer, int index, Map<EquipmentSlot, ItemStack> value) {
        if (value.isEmpty()) {
            throw new IllegalArgumentException("No slot in a packet of equipment");
        }
        int at = index;
        int remaining = value.size();
        for (Map.Entry<EquipmentSlot, ItemStack> entry : value.entrySet()) {
            int id = slots.indexOf(entry.getKey());
            if (id < 0) {
                throw new IllegalArgumentException("No id for " + entry.getKey() + " in this release");
            }
            remaining--;
            at = SLOT.encode(buffer, at, remaining > 0 ? id | ANOTHER_FOLLOWS : id);
            at = stack.encode(buffer, at, entry.getValue());
        }
        return at;
    }
}
