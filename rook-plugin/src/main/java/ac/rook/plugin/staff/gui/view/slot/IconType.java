/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.view.slot;

import org.bukkit.inventory.ItemStack;

import java.util.UUID;

// what an icon has besides its material
public sealed interface IconType {

    IconType PLAIN = new Plain();

    record Plain() implements IconType {}

    // the skin of a player who is online
    record Head(UUID player) implements IconType {}

    record Item(ItemStack stack) implements IconType {}
}
