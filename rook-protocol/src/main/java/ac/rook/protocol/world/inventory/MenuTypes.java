/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.inventory;

import ac.rook.protocol.registry.Identifier;

interface MenuTypes {
    MenuType ANVIL = of("anvil");
    MenuType BEACON = of("beacon");
    MenuType CRAFTER_3X3 = of("crafter_3x3");
    MenuType CRAFTING = of("crafting");
    MenuType ENCHANTMENT = of("enchantment");
    MenuType GENERIC_3X3 = of("generic_3x3");
    MenuType GENERIC_9X1 = of("generic_9x1");
    MenuType GENERIC_9X2 = of("generic_9x2");
    MenuType GENERIC_9X3 = of("generic_9x3");
    MenuType GENERIC_9X4 = of("generic_9x4");
    MenuType GENERIC_9X5 = of("generic_9x5");
    MenuType GENERIC_9X6 = of("generic_9x6");
    MenuType HOPPER = of("hopper");
    MenuType LECTERN = of("lectern");
    MenuType LOOM = of("loom");
    MenuType MERCHANT = of("merchant");
    MenuType SHULKER_BOX = of("shulker_box");
    MenuType STONECUTTER = of("stonecutter");

    private static MenuType of(String identifier) {
        return new MenuType(Identifier.parse(identifier));
    }
}
