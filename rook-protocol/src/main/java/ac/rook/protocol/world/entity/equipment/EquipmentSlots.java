/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.equipment;

import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

import java.util.List;

public final class EquipmentSlots {
    private static final List<EquipmentSlot> BEFORE_1_21_5 = List.of(
            EquipmentSlot.MAINHAND,
            EquipmentSlot.OFFHAND,
            EquipmentSlot.FEET,
            EquipmentSlot.LEGS,
            EquipmentSlot.CHEST,
            EquipmentSlot.HEAD,
            EquipmentSlot.BODY);
    private static final List<EquipmentSlot> FROM_1_21_5 = List.of(
            EquipmentSlot.MAINHAND,
            EquipmentSlot.OFFHAND,
            EquipmentSlot.FEET,
            EquipmentSlot.LEGS,
            EquipmentSlot.CHEST,
            EquipmentSlot.HEAD,
            EquipmentSlot.BODY,
            EquipmentSlot.SADDLE);

    public List<EquipmentSlot> of(Protocol protocol) {
        return protocol.isBefore(Release.V1_21_5) ? BEFORE_1_21_5 : FROM_1_21_5;
    }
}
