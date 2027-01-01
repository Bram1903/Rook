/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.data;

import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.equipment.EquipmentCodec;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.entity.equipment.EquipmentSlots;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.codec.ItemStackCodecs;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class SetEquipment extends EntityPacket {
    private static final NullableField<Map<EquipmentSlot, ItemStack>> EQUIPMENT = new NullableField<>(1);

    public SetEquipment(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        CodecByProtocol<ItemStack> stacks = new ItemStackCodecs().optional();
        EquipmentSlots slots = new EquipmentSlots();
        codecs.from(
                Release.V1_21_4,
                ENTITY_ID.asVarInt(),
                EQUIPMENT.as(protocol -> new EquipmentCodec(slots.of(protocol.protocol()), stacks.on(protocol))));
    }

    public Set<EquipmentSlot> slots() {
        return equipment().keySet();
    }

    public @Nullable ItemStack item(EquipmentSlot slot) {
        return equipment().get(slot);
    }

    public void item(EquipmentSlot slot, @Nullable ItemStack item) {
        Map<EquipmentSlot, ItemStack> equipment = new LinkedHashMap<>(equipment());
        if (item == null) {
            equipment.remove(slot);
        } else {
            equipment.put(slot, item);
        }
        values.set(EQUIPMENT, Collections.unmodifiableMap(equipment));
    }

    private Map<EquipmentSlot, ItemStack> equipment() {
        Map<EquipmentSlot, ItemStack> equipment = values.nullableAt(EQUIPMENT);
        return equipment == null ? Map.of() : equipment;
    }
}
