/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.equipment;

public final class EquipmentSlotGroup {
    public static final EquipmentSlotGroup ANY = new EquipmentSlotGroup("any");
    public static final EquipmentSlotGroup MAINHAND = new EquipmentSlotGroup("mainhand");
    public static final EquipmentSlotGroup OFFHAND = new EquipmentSlotGroup("offhand");
    public static final EquipmentSlotGroup HAND = new EquipmentSlotGroup("hand");
    public static final EquipmentSlotGroup FEET = new EquipmentSlotGroup("feet");
    public static final EquipmentSlotGroup LEGS = new EquipmentSlotGroup("legs");
    public static final EquipmentSlotGroup CHEST = new EquipmentSlotGroup("chest");
    public static final EquipmentSlotGroup HEAD = new EquipmentSlotGroup("head");
    public static final EquipmentSlotGroup ARMOR = new EquipmentSlotGroup("armor");
    public static final EquipmentSlotGroup BODY = new EquipmentSlotGroup("body");
    public static final EquipmentSlotGroup SADDLE = new EquipmentSlotGroup("saddle");

    private final String name;

    private EquipmentSlotGroup(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
