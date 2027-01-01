/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.equipment;

public final class EquipmentSlot {
    public static final EquipmentSlot MAINHAND = new EquipmentSlot("mainhand");
    public static final EquipmentSlot FEET = new EquipmentSlot("feet");
    public static final EquipmentSlot LEGS = new EquipmentSlot("legs");
    public static final EquipmentSlot CHEST = new EquipmentSlot("chest");
    public static final EquipmentSlot HEAD = new EquipmentSlot("head");
    public static final EquipmentSlot OFFHAND = new EquipmentSlot("offhand");
    public static final EquipmentSlot BODY = new EquipmentSlot("body");
    public static final EquipmentSlot SADDLE = new EquipmentSlot("saddle");

    private final String name;

    private EquipmentSlot(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
