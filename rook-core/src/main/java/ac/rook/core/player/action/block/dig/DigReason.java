/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import lombok.Getter;

public enum DigReason {
    START_NOT_SEEN("a break whose start Rook did not see"),
    BLOCK_NOT_CERTAIN("the block broken is not certain"),
    GAME_MODE("the game mode may be creative or spectator");

    @Getter
    private final String description;

    DigReason(String description) {
        this.description = description;
    }
}
