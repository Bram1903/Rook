/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.order;

public enum OrderViolation {
    NONE,
    SLOT_ATTACK,
    SLOT_USE,
    SLOT_BREAK,
    INVENTORY_ORDER,
    POST_ATTACK,
    POST_USE,
    POST_BREAK,
    POST_SWING,
    POST_SLOT,
    POST_INVENTORY,
    POST_INPUT,
    PONG_TICK,
    TELEPORT_TICK,
    INVENTORY_TICK
}
