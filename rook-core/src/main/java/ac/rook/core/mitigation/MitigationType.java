/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation;

import lombok.Getter;

@Getter
public enum MitigationType {
    ATTACK("Attacks blocked"),
    ATTACK_DAMAGE("Damage lowered"),
    ATTACK_REACH("Reach lowered"),
    DEFENSE("Takes more damage"),
    SHIELD("Shield disabled when hit"),
    INTERACT("Interactions blocked"),
    ITEM_USE("Item use blocked"),
    SLOT("Slot changes blocked"),
    SPRINT("Sprint starts blocked"),
    REGENERATION("Regeneration blocked"),
    INVENTORY_CLICK("Inventory clicks blocked"),
    BLOCK_BREAK("Breaking blocked"),
    BLOCK_PLACE("Placing blocked"),
    GLIDE("Gliding blocked"),
    RIDE("Riding blocked"),
    TICK("Movement blocked"),
    MOVE("Movement blocked"),
    SETBACK("Set back"),
    GROUND("Ground corrected"),
    PACKET("Packet cancelled");

    private final String displayName;

    MitigationType(String displayName) {
        this.displayName = displayName;
    }
}
