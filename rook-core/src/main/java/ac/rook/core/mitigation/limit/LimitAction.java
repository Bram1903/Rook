/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit;

import ac.rook.core.mitigation.MitigationType;
import lombok.Getter;

@Getter
public enum LimitAction {
    ATTACK("Hit cancelled"),
    INTERACT("Interaction cancelled"),
    INVENTORY_CLICK("Inventory click cancelled"),
    ITEM_USE("Item use cancelled"),
    BLOCK_BREAK("Break cancelled"),
    BLOCK_PLACE("Placement cancelled"),
    SETBACK("Movement set back"),
    PAUSE("Connection paused"),
    DISCONNECT("Disconnected");

    private final String displayName;

    LimitAction(String displayName) {
        this.displayName = displayName;
    }

    public static LimitAction of(MitigationType type) {
        return switch (type) {
            case ATTACK -> ATTACK;
            case INTERACT -> INTERACT;
            case INVENTORY_CLICK -> INVENTORY_CLICK;
            case ITEM_USE -> ITEM_USE;
            case BLOCK_BREAK -> BLOCK_BREAK;
            case BLOCK_PLACE -> BLOCK_PLACE;
            default -> throw new IllegalArgumentException("No limit cancels " + type);
        };
    }
}
