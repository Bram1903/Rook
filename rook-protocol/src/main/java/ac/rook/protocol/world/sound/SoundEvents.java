/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.sound;

import ac.rook.protocol.registry.Identifier;

interface SoundEvents {
    SoundEvent ITEM_ARMOR_EQUIP_GENERIC = of("item.armor.equip_generic");
    SoundEvent ITEM_SHEARS_SNIP = of("item.shears.snip");

    private static SoundEvent of(String identifier) {
        return SoundEvent.of(Identifier.parse(identifier));
    }
}
