/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.enchantment;

import ac.rook.protocol.registry.Identifier;

interface Enchantments {
    Enchantment BINDING_CURSE = of("binding_curse");
    Enchantment RIPTIDE = of("riptide");

    private static Enchantment of(String identifier) {
        return new Enchantment(Identifier.parse(identifier));
    }
}
